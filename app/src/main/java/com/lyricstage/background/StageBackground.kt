package com.lyricstage.background

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.lyricstage.core.palette.Colour
import com.lyricstage.core.palette.StagePalette
import com.lyricstage.palette.downscale
import com.lyricstage.settings.BackgroundMode
import com.lyricstage.settings.ArtworkStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

/** Shader time in seconds, shared by the background and the ripple emitter. */
class BackgroundClock {
    private var last = System.nanoTime()
    private var acc = 0f
    var speed = 1f

    /**
     * Advanced by real elapsed time scaled by [speed] rather than scaled after the fact,
     * so changing the speed never jumps the clock: ripples in flight keep their ages and
     * the noise field stays continuous.
     */
    fun seconds(): Float {
        val now = System.nanoTime()
        acc += ((now - last) / 1e9).toFloat() * speed
        last = now
        return acc
    }
}

@Composable
fun StageBackground(
    mode: BackgroundMode,
    palette: StagePalette,
    art: Bitmap?,
    ripples: RippleEmitter,
    clock: BackgroundClock,
    reduceMotion: Boolean,
    /** False while paused, with no lyrics, or for instrumentals: the background holds still. */
    animate: Boolean,
    /** Battery saver: pure black, so OLED pixels stay off. */
    black: Boolean,
    modifier: Modifier = Modifier,
    /** Pool brightness, 0 to 2 (Settings). */
    pools: Float = 1f,
    /** Ripple strength, 0 to 2 (Settings). */
    rippleStrength: Float = 1f,
    /** The shared liquid field, so glass lyrics and glass panels see this background.
     *  Null makes its own - a preview, or nothing else needs to look through it. */
    field: LiquidGlassField? = null,
    /** With the Artwork background: blurred, or a record turning. */
    artworkStyle: ArtworkStyle = ArtworkStyle.BLUR,
    /** A song's scene, drawn as the background in place of the usual one; on the liquid
     *  background it is drawn into the captured layer, so glass panels show it too. */
    scene: (@Composable () -> Unit)? = null,
) {
    clock.speed = if (reduceMotion) 0.25f else 1f
    if (black) {
        Canvas(modifier.fillMaxSize()) { drawRect(Color.Black) }
        return
    }
    Box(modifier.fillMaxSize()) {
        // every mode shows the background through the same filmic tail as the glass
        // shader, so a light cover reads as the stage always draws it - yellow as olive,
        // green as dark green, light grey as grey - and the light lyric shade clears its
        // contrast bar in all of them alike
        val shownBase = Colour.rolled(palette.base)
        when {
            mode == BackgroundMode.SOLID -> Canvas(Modifier.fillMaxSize()) { drawRect(Color(shownBase)) }
            mode == BackgroundMode.ARTWORK && art != null -> {
                if (artworkStyle == ArtworkStyle.TURNTABLE) ArtworkTurntable(art, shownBase, clock, animate && !reduceMotion)
                else ArtworkBlur(art, shownBase)
                scene?.invoke()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> LiquidGlass(palette, ripples, clock, animate && scene == null, pools, rippleStrength, field, scene)
            else -> GradientFallback(palette, clock, animate, pools)
        }
        // the lyrics' own shadow carries their readability on any background colour, so no
        // scrim is laid over the stage
    }
}

/** Liquid glass on API 33+, rendered at a third of the resolution and scaled up (it is soft). */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun LiquidGlass(
    palette: StagePalette,
    ripples: RippleEmitter,
    clock: BackgroundClock,
    animate: Boolean,
    pools: Float,
    rippleStrength: Float,
    field: LiquidGlassField?,
    scene: (@Composable () -> Unit)?,
) {
    // the field is shared with the glass lyrics and the glass panels when there is one;
    // otherwise this background keeps its own
    val f = field ?: remember { LiquidGlassField() }
    val brush = remember(f) { ShaderBrush(f.shader) }
    var full by remember { mutableStateOf(IntSize.Zero) }
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) { animateTime(time, clock, animate) }
    val density = LocalDensity.current
    // recorded, so the glass panels can draw this same low-resolution layer behind them
    // rather than run the field shader again at full resolution
    val captured = rememberGraphicsLayer()
    DisposableEffect(f, captured) {
        f.backdropLayer = captured
        onDispose { if (f.backdropLayer === captured) f.backdropLayer = null }
    }
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { full = it }
            .drawWithContent {
                captured.record { this@drawWithContent.drawContent() }
                drawLayer(captured)
            },
    ) {
        if (full.width == 0) return@Box
        val w = (full.width / SCALE).coerceAtLeast(2)
        val h = (full.height / SCALE).coerceAtLeast(2)
        val sizeDp = with(density) { DpSize(w.toDp(), h.toDp()) }
        Canvas(
            Modifier
                .requiredSize(sizeDp)
                .graphicsLayer {
                    // offscreen so the layer rasterises at low resolution, then scales up
                    compositingStrategy = CompositingStrategy.Offscreen
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = full.width / w.toFloat()
                    scaleY = full.height / h.toFloat()
                },
        ) {
            // the sync carries the field to the glass lyrics and the glass panels too
            f.sync(palette, ripples.data, time.floatValue, pools, rippleStrength, size.width, size.height, full.width.toFloat(), full.height.toFloat())
            drawRect(brush)
        }
        scene?.invoke()
    }
}

/** Below API 33: slowly drifting radial pools of the accent colours. */
@Composable
private fun GradientFallback(palette: StagePalette, clock: BackgroundClock, animate: Boolean, pools: Float = 1f) {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) { animateTime(time, clock, animate) }
    val base = Color(Colour.rolled(palette.base))
    val accents = palette.accents.map { Color(it) }
    Canvas(Modifier.fillMaxSize()) {
        val t = time.floatValue
        drawRect(base)
        val r = size.maxDimension * 0.65f
        accents.forEachIndexed { i, c ->
            val phase = t * (0.05f + i * 0.013f) + i * 2.1f
            val centre = Offset(
                size.width * (0.5f + 0.35f * cos(phase)),
                size.height * (0.5f + 0.35f * sin(phase * 1.3f)),
            )
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = (0.42f * pools).coerceIn(0f, 1f)), Color.Transparent), centre, r), r, centre)
        }
    }
}

/** Album art, heavily blurred: downscaled then drawn large with filtering, plus a RenderEffect blur on API 31+. */
@Composable
private fun ArtworkBlur(art: Bitmap, shownBase: Int) {
    // downscaled off the main thread: the old copy(ARGB_8888) of a full-size cover stalled
    // composition on every artwork change
    val small by produceState<ImageBitmap?>(null, art) {
        value = withContext(Dispatchers.Default) { downscale(art, 24, 24).asImageBitmap() }
    }
    val sb = small
    Canvas(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    renderEffect = BlurEffect(60f, 60f, TileMode.Clamp)
                }
            },
    ) {
        drawRect(Color(shownBase))
        if (sb != null) {
            // cover the stage, keeping the square art centred
            val side = size.maxDimension
            drawImage(
                sb,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(sb.width, sb.height),
                dstOffset = IntOffset(((size.width - side) / 2).toInt(), ((size.height - side) / 2).toInt()),
                dstSize = IntSize(side.toInt(), side.toInt()),
                alpha = 0.85f,
                filterQuality = FilterQuality.Low,
            )
        }
    }
}

/**
 * The cover as a record on a turntable: the sleeve's colours blurred behind, a black disc
 * with fine grooves and a sheen, the cover as its round label, turning at 33 1/3 while
 * the music plays, and the tonearm resting in the groove.
 */
@Composable
private fun ArtworkTurntable(art: Bitmap, shownBase: Int, clock: BackgroundClock, animate: Boolean) {
    val label by produceState<ImageBitmap?>(null, art) {
        value = withContext(Dispatchers.Default) { downscale(art, 256, 256).asImageBitmap() }
    }
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) { animateTime(time, clock, animate) }
    Box(Modifier.fillMaxSize()) {
        ArtworkBlur(art, shownBase)
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.35f))
            val r = minOf(size.width * 0.62f, size.height * 0.36f)
            val c = Offset(size.width * 0.5f, size.height * 0.62f)
            // the platter's shadow and the disc
            drawCircle(Color.Black.copy(alpha = 0.5f), r * 1.04f, c + Offset(0f, r * 0.03f))
            drawCircle(Color(0xFF111114), r, c)
            // grooves: fine rings, a little lighter every few
            var g = r * 0.97f
            var i = 0
            while (g > r * 0.36f) {
                drawCircle(Color.White.copy(alpha = if (i % 5 == 0) 0.06f else 0.025f), g, c, style = Stroke(1f))
                g -= r * 0.012f
                i++
            }
            // the sheen: light caught on two opposite sides of the vinyl, fixed while it turns
            drawCircle(
                Brush.sweepGradient(
                    0f to Color.Transparent, 0.1f to Color.White.copy(alpha = 0.12f), 0.2f to Color.Transparent,
                    0.5f to Color.Transparent, 0.6f to Color.White.copy(alpha = 0.1f), 0.7f to Color.Transparent,
                    1f to Color.Transparent, center = c,
                ),
                r, c,
            )
            // the label: the cover, round, turning at 33 1/3
            val lb = label
            val lr = r * 0.34f
            if (lb != null) {
                val angle = (time.floatValue * 200f) % 360f
                rotate(angle, c) {
                    clipPath(Path().apply { addOval(Rect(c, lr)) }) {
                        drawImage(lb, srcOffset = IntOffset.Zero, srcSize = IntSize(lb.width, lb.height),
                            dstOffset = IntOffset((c.x - lr).toInt(), (c.y - lr).toInt()), dstSize = IntSize((lr * 2).toInt(), (lr * 2).toInt()),
                            filterQuality = FilterQuality.Medium)
                    }
                }
            }
            drawCircle(Color(0xFFDDDDDD), r * 0.025f, c)
            // the tonearm: a pivot at the upper right, the arm down to the outer groove
            val pivot = Offset(c.x + r * 0.95f, c.y - r * 1.05f)
            val head = Offset(c.x + r * 0.55f, c.y + r * 0.35f)
            drawCircle(Color(0xFF2A2A30), r * 0.12f, pivot)
            drawCircle(Color(0xFF8A8A94), r * 0.06f, pivot)
            drawLine(Color(0xFFB8B8C2), pivot, head, strokeWidth = r * 0.03f, cap = StrokeCap.Round)
            rotate(-30f, head) {
                drawRect(Color(0xFF2A2A30), topLeft = head - Offset(r * 0.04f, r * 0.02f), size = Size(r * 0.1f, r * 0.14f))
            }
        }
    }
}

private const val SCALE = 3

/**
 * Drives the background's time at 30 fps (every other frame; the motion is slow and soft),
 * or sets it once and stops when the background should hold still.
 */
private suspend fun animateTime(time: MutableFloatState, clock: BackgroundClock, animate: Boolean) {
    time.floatValue = clock.seconds()
    if (!animate) return
    var odd = false
    while (true) withFrameNanos {
        odd = !odd
        if (odd) time.floatValue = clock.seconds()
    }
}
