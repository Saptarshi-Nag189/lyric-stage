package com.lyricstage.background

import android.graphics.Bitmap
import android.graphics.BitmapShader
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

/**
 * A song's scene ([SCENE_AGSL]) drawn over the stage background, at half resolution and
 * scaled up. It fades in over a second when the scene starts. The caller decides whether
 * a scene shows at all; this only draws one.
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
    val shader = remember { runCatching { RuntimeShader(SCENE_AGSL) }.getOrNull() } ?: return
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

    // only the album echo reads the cover; the rest get a 1x1 stand-in
    val artInput by produceState<ArtInput?>(null, art, scene) {
        value = withContext(Dispatchers.Default) {
            val bmp = if (scene == Scene.ALBUM_ECHO && art != null) runCatching { downscale(art, 96, 96) }.getOrNull() else null
            val b = bmp ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            val sh = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
            ArtInput(sh, b.width.toFloat(), b.height.toFloat())
        }
    }
    var full by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    Box(modifier.fillMaxSize().onSizeChanged { full = it }) {
        val ai = artInput ?: return@Box
        if (full.width == 0) return@Box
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
            shader.setFloatUniform("uRes", size.width, size.height)
            shader.setFloatUniform("uTime", t)
            shader.setFloatUniform("uScene", scene.ordinal.toFloat())
            var beat = -1e4f
            var line = -1e4f
            val d = ripples.data
            for (i in 0 until RippleEmitter.MAX) {
                val start = d[i * 4 + 2]
                val strength = d[i * 4 + 3]
                if (strength < 0f) beat = maxOf(beat, start) else if (strength > 0f) line = maxOf(line, start)
            }
            shader.setFloatUniform("uBeat", (t - beat).coerceIn(0f, 100f))
            shader.setFloatUniform("uLine", (t - line).coerceIn(0f, 100f))
            fun set(name: String, c: Int) = shader.setFloatUniform(name, Colour.red(c) / 255f, Colour.green(c) / 255f, Colour.blue(c) / 255f)
            set("uC0", palette.accents[0])
            set("uC1", palette.accents.getOrElse(1) { palette.accents[0] })
            set("uC2", palette.accents.getOrElse(2) { palette.accents[0] })
            set("uBase", palette.base)
            val bands = flag?.colours.orEmpty()
            shader.setFloatUniform("uFlag", (flag?.layout?.ordinal ?: 0).toFloat())
            shader.setFloatUniform("uBands", bands.size.coerceAtLeast(1).toFloat())
            shader.setFloatUniform("uEmblem", (flag?.emblem?.ordinal ?: 0).toFloat())
            shader.setFloatUniform("uEmblemX", flag?.emblemX ?: 0.5f)
            set("uF0", bands.getOrElse(0) { 0xFFFFFF })
            set("uF1", bands.getOrElse(1) { bands.getOrElse(0) { 0xFFFFFF } })
            set("uF2", bands.getOrElse(2) { bands.getOrElse(0) { 0xFFFFFF } })
            set("uEC", flag?.emblemColour ?: 0xFFFFFF)
            shader.setInputShader("uArt", ai.shader)
            shader.setFloatUniform("uArtSize", ai.w, ai.h)
            drawRect(brush)
        }
    }
}

private class ArtInput(val shader: BitmapShader, val w: Float, val h: Float)

private const val SCALE = 2
