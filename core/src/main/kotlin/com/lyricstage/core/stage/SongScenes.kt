package com.lyricstage.core.stage

import com.lyricstage.core.lyrics.Matching
import com.lyricstage.core.lyrics.TitleCleaner

/**
 * Special backgrounds for some songs, drawn over the liquid background in the song's own
 * colours. Each is the app's own animation, inspired by a song, its video or its album -
 * never footage, never a person's likeness.
 */
enum class Scene(val label: String) {
    /** Speed streaks, a checkered sweep, a rev pulse: racing themes (F1). */
    RACING("Racing"),
    /** Scanlines, a tracking band, a soft colour split: 80s videos (the Rickroll). */
    VHS_80S("VHS 80s"),
    /** A striped sun over a neon grid: synthwave and night drives. */
    SYNTHWAVE("Synthwave"),
    RAIN("Rain"),
    SNOW("Snow"),
    PETALS("Petals"),
    FIREFLIES("Fireflies"),
    /** Four-point sparkles that twinkle on the beat. */
    GEMS("Gems"),
    STARFIELD("Starfield"),
    /** Sparks rising and flickering. */
    EMBERS("Embers"),
    /** Light spots from a disco ball off screen. */
    DISCO("Disco"),
    WAVES("Waves"),
    /** Moonlit mist drifting low: spooky and night songs. */
    FOG("Moonlit fog"),
    /** The album cover itself, huge and soft behind the glass, breathing with the beat. */
    ALBUM_ECHO("Album echo"),
}

/** Which songs get a scene. Most songs get none and keep the plain liquid background. */
object SongScenes {
    private class Entry(val title: String, val artist: String, val scene: Scene)

    /** Famous videos and current charts, matched on the exact cleaned title and an artist. */
    private val SONGS = listOf(
        Entry("Never Gonna Give You Up", "Rick Astley", Scene.VHS_80S),
        Entry("Take On Me", "a-ha", Scene.VHS_80S),
        Entry("Wake Me Up Before You Go-Go", "Wham!", Scene.VHS_80S),
        Entry("Africa", "Toto", Scene.VHS_80S),
        Entry("Thriller", "Michael Jackson", Scene.FOG),
        Entry("Dracula", "Tame Impala", Scene.FOG),
        Entry("Blinding Lights", "The Weeknd", Scene.SYNTHWAVE),
        Entry("Starboy", "The Weeknd", Scene.SYNTHWAVE),
        Entry("Nightcall", "Kavinsky", Scene.SYNTHWAVE),
        Entry("Midnight City", "M83", Scene.SYNTHWAVE),
        Entry("Sapphire", "Ed Sheeran", Scene.GEMS),
        Entry("Diamonds", "Rihanna", Scene.GEMS),
        Entry("A Sky Full of Stars", "Coldplay", Scene.STARFIELD),
        Entry("Yellow", "Coldplay", Scene.STARFIELD),
        Entry("Counting Stars", "OneRepublic", Scene.STARFIELD),
        Entry("Set Fire to the Rain", "Adele", Scene.EMBERS),
        Entry("Girl on Fire", "Alicia Keys", Scene.EMBERS),
        Entry("Firework", "Katy Perry", Scene.EMBERS),
        Entry("Umbrella", "Rihanna", Scene.RAIN),
        Entry("Purple Rain", "Prince", Scene.RAIN),
        Entry("Riders on the Storm", "The Doors", Scene.RAIN),
        Entry("All I Want for Christmas Is You", "Mariah Carey", Scene.SNOW),
        Entry("Last Christmas", "Wham!", Scene.SNOW),
        Entry("Let It Go", "Idina Menzel", Scene.SNOW),
        Entry("Snowman", "Sia", Scene.SNOW),
        Entry("Fireflies", "Owl City", Scene.FIREFLIES),
        Entry("Golden Hour", "JVKE", Scene.FIREFLIES),
        Entry("Levitating", "Dua Lipa", Scene.DISCO),
        Entry("Dance the Night", "Dua Lipa", Scene.DISCO),
        Entry("Don't Start Now", "Dua Lipa", Scene.DISCO),
        Entry("Get Lucky", "Daft Punk", Scene.DISCO),
        Entry("Dancing Queen", "ABBA", Scene.DISCO),
        Entry("APT.", "ROSÉ", Scene.DISCO),
        Entry("Flowers", "Miley Cyrus", Scene.PETALS),
        Entry("Ocean Eyes", "Billie Eilish", Scene.WAVES),
        Entry("Waves", "Mr. Probz", Scene.WAVES),
        Entry("Lose My Mind", "Don Toliver", Scene.RACING),
        Entry("Tokyo Drift", "Teriyaki Boyz", Scene.RACING),
        Entry("Life Is a Highway", "Rascal Flatts", Scene.RACING),
        Entry("Shape of You", "Ed Sheeran", Scene.ALBUM_ECHO),
        Entry("Perfect", "Ed Sheeran", Scene.ALBUM_ECHO),
    )

    /** Whole albums and soundtracks with a theme of their own. */
    private val ALBUMS = listOf(
        Regex("""\bF1\b""", RegexOption.IGNORE_CASE) to Scene.RACING,
        Regex("""\b(christmas|xmas|holiday)\b""", RegexOption.IGNORE_CASE) to Scene.SNOW,
        Regex("""\b(synthwave|outrun|retrowave)\b""", RegexOption.IGNORE_CASE) to Scene.SYNTHWAVE,
    )

    /** A few strong words in a title. Checked last, on whole words only. */
    private val KEYWORDS = listOf(
        Regex("""\b(rain|rainy|raining|storm)\b""") to Scene.RAIN,
        Regex("""\b(snow|snowfall|winter|frozen)\b""") to Scene.SNOW,
        Regex("""\b(fire|flames?|burn|burning|embers?)\b""") to Scene.EMBERS,
        Regex("""\b(stars?|starlight|galaxy|cosmic)\b""") to Scene.STARFIELD,
        Regex("""\b(diamonds?|sapphire|crystals?|jewel)\b""") to Scene.GEMS,
        Regex("""\b(ocean|sea|waves?|tide)\b""") to Scene.WAVES,
        Regex("""\b(neon|nightdrive|night drive|midnight)\b""") to Scene.SYNTHWAVE,
        Regex("""\b(disco|dance floor|dancefloor)\b""") to Scene.DISCO,
        Regex("""\b(petals?|blossoms?|sakura|cherry blossom)\b""") to Scene.PETALS,
        Regex("""\b(fireflies|firefly)\b""") to Scene.FIREFLIES,
    )

    /** The scene for a song, or null for the plain background. */
    fun match(title: String, artist: String, album: String?): Scene? {
        val t = Matching.norm(TitleCleaner.cleanTitle(title))
        if (t.isEmpty()) return null
        val artists = artist.split(ARTIST_SPLIT).map { Matching.norm(it) }.filter { it.isNotEmpty() }
        for (e in SONGS) {
            if (Matching.norm(e.title) != t) continue
            val a = Matching.norm(e.artist)
            if (artists.any { it == a || it.contains(a) || a.contains(it) }) return e.scene
        }
        if (!album.isNullOrBlank()) for ((re, scene) in ALBUMS) if (re.containsMatchIn(album)) return scene
        for ((re, scene) in KEYWORDS) if (re.containsMatchIn(t)) return scene
        return null
    }

    private val ARTIST_SPLIT = Regex("""\s*(?:,|&|\sx\s|\sfeat\.?\s|\sft\.?\s|\sand\s|\swith\s)\s*""", RegexOption.IGNORE_CASE)
}
