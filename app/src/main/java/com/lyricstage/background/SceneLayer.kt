package com.lyricstage.background

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color as AColor
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import com.lyricstage.core.palette.Colour
import com.lyricstage.core.palette.StagePalette
import com.lyricstage.core.stage.Scene
import com.lyricstage.core.stage.SceneMatch
import com.lyricstage.palette.downscale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor

/**
 * A song's scene drawn as the stage's background, at half resolution and scaled up. Each
 * scene is its own shader (see [sceneSource]), built once when the scene first shows. It
 * fades in over a second. The caller decides whether a scene shows at all.
 *
 * The scene keeps time with the music: real beats when the beat listener hears them,
 * otherwise a steady 113 beats a minute so the dancers never freeze; a word after a pause
 * counts as a new line.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun SceneLayer(
    match: SceneMatch,
    palette: StagePalette,
    art: Bitmap?,
    ripples: RippleEmitter,
    clock: BackgroundClock,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val scene = match.scene
    val flag = match.flag
    val shader = remember(scene) { runCatching { RuntimeShader(sceneSource(scene)) }.getOrNull() } ?: return
    val brush = remember(shader) { ShaderBrush(shader) }
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        time.floatValue = clock.seconds()
        if (!animate) return@LaunchedEffect
        var odd = false
        while (true) withFrameNanos {
            odd = !odd
            if (odd) time.floatValue = clock.seconds()
        }
    }
    val fade = remember(match) { Animatable(0f) }
    LaunchedEffect(match) { fade.animateTo(1f, tween(1000)) }
    val beat = remember(match) { SceneBeat(clock.seconds()) }

    // the album scene reads the cover as a 4x4 grid of colours and how busy its edges are
    val cover by produceState<CoverInput?>(null, art, scene) {
        value = if (scene != Scene.ALBUM_ART) null else withContext(Dispatchers.Default) { CoverInput.of(art) }
    }
    var full by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    Box(modifier.fillMaxSize().onSizeChanged { full = it }) {
        if (full.width == 0) return@Box
        if (scene == Scene.ALBUM_ART && cover == null) return@Box
        val w = (full.width / SCALE).coerceAtLeast(2)
        val h = (full.height / SCALE).coerceAtLeast(2)
        val sizeDp = with(density) { DpSize(w.toDp(), h.toDp()) }
        Canvas(
            Modifier
                .requiredSize(sizeDp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = full.width / w.toFloat()
                    scaleY = full.height / h.toFloat()
                    alpha = fade.value
                },
        ) {
            val t = time.floatValue
            beat.update(ripples, t)
            shader.setFloatUniform("uRes", size.width, size.height)
            shader.setFloatUniform("uTime", t)
            shader.setFloatUniform("uBeat", beat.sinceBeat)
            shader.setFloatUniform("uBeatN", beat.count)
            shader.setFloatUniform("uLine", beat.sinceLine)
            shader.setFloatUniform("uIntro", t - beat.start)
            fun set(name: String, c: Int) = shader.setFloatUniform(name, Colour.red(c) / 255f, Colour.green(c) / 255f, Colour.blue(c) / 255f)
            set("uC0", palette.accents[0])
            set("uC1", palette.accents.getOrElse(1) { palette.accents[0] })
            set("uC2", palette.accents.getOrElse(2) { palette.accents[0] })
            set("uBase", palette.base)
            // the four newest ripples: where, how old, how strong
            val d = ripples.data
            val order = (0 until RippleEmitter.MAX).sortedByDescending { d[it * 4 + 2] }
            for (k in 0 until 4) {
                val i = order[k]
                val strength = abs(d[i * 4 + 3])
                val age = t - d[i * 4 + 2]
                if (strength > 0f && age >= 0f) shader.setFloatUniform("uR$k", d[i * 4], d[i * 4 + 1], age, strength)
                else shader.setFloatUniform("uR$k", 0f, 0f, 99f, 0f)
            }
            if (scene == Scene.FLAG) {
                val bands = flag?.colours.orEmpty()
                shader.setFloatUniform("uFlag", (flag?.layout?.ordinal ?: 0).toFloat())
                shader.setFloatUniform("uBands", bands.size.coerceAtLeast(1).toFloat())
                shader.setFloatUniform("uEmblem", (flag?.emblem?.ordinal ?: 0).toFloat())
                shader.setFloatUniform("uEmblemX", flag?.emblemX ?: 0.5f)
                set("uF0", bands.getOrElse(0) { 0xFFFFFF })
                set("uF1", bands.getOrElse(1) { bands.getOrElse(0) { 0xFFFFFF } })
                set("uF2", bands.getOrElse(2) { bands.getOrElse(0) { 0xFFFFFF } })
                set("uEC", flag?.emblemColour ?: 0xFFFFFF)
            }
            cover?.let {
                shader.setInputShader("uGrid", it.grid)
                shader.setFloatUniform("uEdge", it.edge)
            }
            drawRect(brush)
        }
    }
}

/** The scene's sense of the music's time, kept between frames. */
private class SceneBeat(val start: Float) {
    var sinceBeat = 0f
    var count = 0f
    var sinceLine = 99f
    private var lastWord = -1e9f
    private var lineAt = -1e9f

    fun update(r: RippleEmitter, t: Float) {
        if (t - r.lastBeat < 1.5f) {
            sinceBeat = (t - r.lastBeat).coerceAtLeast(0f)
            count = r.beats.toFloat()
        } else {
            val s = t - start
            sinceBeat = s % PERIOD
            count = floor(s / PERIOD)
        }
        // the newest sung word; one after a pause starts a new line
        val d = r.data
        var newest = -1e9f
        for (i in 0 until RippleEmitter.MAX) if (d[i * 4 + 3] > 0f) newest = maxOf(newest, d[i * 4 + 2])
        if (newest > lastWord) {
            if (newest - lastWord > LINE_GAP) lineAt = newest
            lastWord = newest
        }
        sinceLine = (t - lineAt).coerceIn(0f, 99f)
    }

    companion object {
        const val PERIOD = 60f / 113f
        const val LINE_GAP = 0.6f
    }
}

/** The cover as the album scene reads it: a 4x4 grid of its colours, and its edge energy. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class CoverInput(val grid: BitmapShader, val edge: Float) {
    companion object {
        fun of(art: Bitmap?): CoverInput {
            val small = art?.let { runCatching { downscale(it, 16, 16) }.getOrNull() }
            val grid = small?.let { runCatching { downscale(it, 4, 4) }.getOrNull() }
                ?: Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(AColor.rgb(60, 50, 90)) }
            var edge = 0.3f
            if (small != null) {
                var sum = 0f
                for (y in 0 until 15) for (x in 0 until 15) {
                    val c = small.getPixel(x, y)
                    val r = small.getPixel(x + 1, y)
                    val b = small.getPixel(x, y + 1)
                    sum += lumDiff(c, r) + lumDiff(c, b)
                }
                edge = (sum / (15 * 15 * 2) / 60f).coerceIn(0f, 1f)
            }
            val shader = BitmapShader(grid, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
            return CoverInput(shader, edge)
        }

        private fun lumDiff(a: Int, b: Int): Float {
            fun l(c: Int) = 0.299f * AColor.red(c) + 0.587f * AColor.green(c) + 0.114f * AColor.blue(c)
            return abs(l(a) - l(b))
        }
    }
}

private const val SCALE = 2
