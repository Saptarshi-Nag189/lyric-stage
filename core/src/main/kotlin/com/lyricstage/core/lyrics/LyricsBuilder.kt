package com.lyricstage.core.lyrics

import com.lyricstage.core.text.Script
import com.lyricstage.core.text.Tokenizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Turns parsed LRC rows into stage-ready lines with word timings. */
object LyricsBuilder {
    private val NORM = Regex("[^\\p{L}\\p{N}]")

    fun fromLrc(raw: String, durationMs: Long?): Lyrics {
        val rows = LrcParser.parse(raw)
        val lines = build(rows, durationMs)
        val kind = if (rows.any { it.wordStarts != null }) LyricsKind.WORD_SYNCED else LyricsKind.LINE_SYNCED
        return Lyrics(kind, lines)
    }

    fun plain(text: String): Lyrics = Lyrics(LyricsKind.PLAIN, plainText = text.trim())

    private data class Row(val raw: RawLine, var sub: String? = null)

    /** Rows that share a timestamp are one lyric plus its romanisation or translation. */
    private fun mergeSameTime(input: List<RawLine>): List<Row> {
        val out = ArrayList<Row>()
        for (r in input) {
            val prev = out.lastOrNull()
            if (prev != null && r.text.isNotEmpty() && prev.raw.text.isNotEmpty() && abs(prev.raw.startMs - r.startMs) < 50) {
                prev.sub = prev.sub?.let { "$it / ${r.text}" } ?: r.text
            } else {
                out += Row(r)
            }
        }
        return out
    }

    private fun norm(t: String) = t.lowercase().replace(NORM, "")

    /**
     * Some word-timed sources give a backing vocal its own line, sung at the same time as
     * the main one (Sapphire, Superheroes). The stage shows one line at a time, the one
     * that started last, so the backing line took over mid-line and the rest of the main
     * line was never shown. Two word-timed lines are sung together when the second starts
     * before the first's last word has begun; they become one line, the shorter one as
     * backing words in parentheses - the way most sources write a backing vocal anyway -
     * placed before or after the main words by which started first. Lines that merely
     * touch (a held last note running into the next line) are left alone.
     */
    internal fun mergeOverlaps(input: List<RawLine>): List<RawLine> {
        val out = ArrayList<RawLine>()
        for (r in input) {
            val prev = out.lastOrNull()
            val pw = prev?.wordStarts
            val rw = r.wordStarts
            if (prev == null || pw.isNullOrEmpty() || rw.isNullOrEmpty() || r.startMs >= pw.last().startMs - OVERLAP_MS) {
                out += r
                continue
            }
            val (main, backing) = if (rw.size > pw.size) r to prev else prev to r
            val inner = backing.wordStarts!!
            val wrapped = if (backing.text.trim().startsWith("(")) inner else inner.mapIndexed { i, w ->
                var t = w.text
                if (i == 0) t = "($t"
                if (i == inner.lastIndex) t = "$t)"
                w.copy(text = t)
            }
            val bText = backing.text.trim().let { if (it.startsWith("(")) it else "($it)" }
            val first = backing.startMs < main.startMs
            out[out.lastIndex] = RawLine(
                startMs = min(main.startMs, backing.startMs),
                text = if (first) "$bText ${main.text.trim()}" else "${main.text.trim()} $bText",
                wordStarts = if (first) wrapped + main.wordStarts!! else main.wordStarts!! + wrapped,
            )
        }
        return out
    }

    fun build(input: List<RawLine>, durationMs: Long?): List<LyricLine> {
        val rows = mergeSameTime(mergeOverlaps(input))
        val counts = HashMap<String, Int>()
        for (r in rows) if (r.raw.text.isNotEmpty()) counts.merge(norm(r.raw.text), 1, Int::plus)

        val pace = learnPace(rows)
        val lines = ArrayList<LyricLine>()
        for (i in rows.indices) {
            val r = rows[i].raw
            if (r.text.isEmpty()) continue // empty timestamp: instrumental break marker
            val nextRaw = rows.getOrNull(i + 1)?.raw
            val next = nextRaw?.startMs ?: max(r.startMs + 4000, durationMs ?: (r.startMs + 8000))
            val gap = max(300L, next - r.startMs)
            val script = Script.detect(r.text)

            var words: List<LyricWord> = if (!r.wordStarts.isNullOrEmpty()) {
                val timed = if (script == Script.JAPANESE) regroupJapanese(r.wordStarts) else r.wordStarts
                timed.mapIndexed { idx, w ->
                    val end = w.endMs ?: timed.getOrNull(idx + 1)?.startMs ?: min(next, w.startMs + 1200)
                    LyricWord(w.text, w.startMs, max(end, w.startMs + 1))
                }
            } else {
                val tokens = Tokenizer.tokenize(r.text, script)
                val estimated = WordTimingEstimator.lineWeight(r.text, script) * WordTimingEstimator.msPerWeight(script) * pace
                // the words are anchored at both ends of the line's slot: they start with the
                // line and are stretched to end with it, so the fill reads through the whole
                // line instead of dying out early and leaving its tail wordless - but never
                // past 1.35x a natural pace (a longer gap is an instrumental break, not slow
                // singing) and never into the next line
                val span = min(gap * 0.95, max(600.0, estimated * 1.35)).toLong()
                WordTimingEstimator.estimate(tokens, script, r.startMs, span)
            }
            words = markBackingAndEmphasis(words)

            val lastWordEnd = words.lastOrNull()?.endMs ?: (r.startMs + 1000)
            var nextSung = next
            for (k in i + 1 until rows.size) if (rows[k].raw.text.isNotEmpty()) { nextSung = rows[k].raw.startMs; break }
            // Keep the line up until the next one. Only a real break (marked, or a long
            // silence) or the last line ends it early.
            var end = nextSung
            val explicitBreak = nextRaw != null && nextRaw.text.isEmpty()
            if (nextRaw == null || nextSung - lastWordEnd > 14_000) {
                end = min(nextSung, max(lastWordEnd + 5000, r.startMs + 9000))
            } else if (explicitBreak && nextSung - next >= 10_000) {
                end = next
            }
            lines += LyricLine(
                index = lines.size,
                text = r.text,
                startMs = r.startMs,
                endMs = max(end, lastWordEnd),
                words = words,
                script = script,
                sub = rows[i].sub,
                repeats = counts[norm(r.text)] ?: 1,
            )
        }
        return lines
    }

    /**
     * Learn the song's singing pace from lines followed closely by another line: ballads
     * stretch syllables far longer than rap. Returns a multiplier on the default pace.
     */
    private fun learnPace(rows: List<Row>): Double {
        val paces = ArrayList<Double>()
        for (i in 0 until rows.size - 1) {
            val r = rows[i].raw
            val n = rows[i + 1].raw
            if (r.text.isEmpty() || n.text.isEmpty()) continue
            val script = Script.detect(r.text)
            val total = WordTimingEstimator.lineWeight(r.text, script)
            val gap = n.startMs - r.startMs
            if (total > 0 && gap in 501..11_999) paces += gap / total / WordTimingEstimator.msPerWeight(script)
        }
        if (paces.size < 4) return 1.0
        paces.sort()
        // lines usually fill about 85 % of their slot
        return (paces[paces.size / 2] * 0.85).coerceIn(0.6, 3.0)
    }

    /**
     * Word-timed Japanese often comes one character (or mora) per token. Merge tokens into the
     * same short phrases the tokenizer would make, keeping the first start and the last end.
     */
    private fun regroupJapanese(tokens: List<TimedToken>): List<TimedToken> {
        val joined = tokens.joinToString("") { it.text }
        val phrases = Tokenizer.tokenize(joined, Script.JAPANESE)
        if (phrases.size >= tokens.size) return tokens
        val out = ArrayList<TimedToken>(phrases.size)
        var t = 0
        for (phrase in phrases) {
            val first = tokens.getOrNull(t) ?: break
            var text = ""
            var last = first
            while (t < tokens.size && text.length < phrase.length) {
                last = tokens[t]
                text += tokens[t].text
                t++
            }
            out += TimedToken(first.startMs, text, last.endMs ?: tokens.getOrNull(t)?.startMs)
        }
        while (t < tokens.size) out += tokens[t++]
        return out
    }

    /** How far before the first line's last word a line must start to count as sung with it. */
    private const val OVERLAP_MS = 100L

    private fun markBackingAndEmphasis(words: List<LyricWord>): List<LyricWord> {
        if (words.isEmpty()) return words
        val mean = words.sumOf { it.durationMs }.toDouble() / words.size
        var depth = 0
        return words.map { w ->
            if (w.text.contains('(')) depth++
            val backing = depth > 0
            if (w.text.contains(')')) depth = max(0, depth - 1)
            w.copy(backing = backing, emphasis = words.size >= 3 && w.durationMs > mean * 1.7)
        }
    }
}
