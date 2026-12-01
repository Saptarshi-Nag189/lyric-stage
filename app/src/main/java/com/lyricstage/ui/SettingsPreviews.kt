package com.lyricstage.ui

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lyricstage.R
import com.lyricstage.background.BackgroundClock
import com.lyricstage.background.LiquidGlassBody
import com.lyricstage.background.LiquidGlassField
import com.lyricstage.background.StageGlassField
import com.lyricstage.background.RippleEmitter
import com.lyricstage.background.StageBackground
import com.lyricstage.core.palette.StagePalette
import com.lyricstage.core.stage.Ripple
import com.lyricstage.settings.ArtworkStyle
import com.lyricstage.settings.BackgroundMode
import com.lyricstage.stage.LyricFont
import com.lyricstage.stage.StageFonts
import com.lyricstage.stage.drawGlassWordPass
import com.lyricstage.stage.drawGlassText
import com.lyricstage.ui.theme.Ui
import kotlinx.coroutines.delay
import kotlin.random.Random

/** A lyric line in the chosen lyric font, sung word highlighted, on the current palette. */
@Composable
fun FontPreview(lyricFont: LyricFont, palette: StagePalette) {
    val lyrics = remember(lyricFont) { StageFonts.lyrics(lyricFont) }
    val text = Color(palette.text)
    val hl = Color(palette.accents.first())
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(palette.base)).padding(18.dp),
    ) {
        Text(
            buildAnnotatedString {
                append("Never gonna ")
                withStyle(SpanStyle(color = hl)) { append("give") }
                withStyle(SpanStyle(color = text.copy(alpha = 0.32f))) { append(" you up") }
            },
            color = text,
            style = TextStyle(fontFamily = lyrics, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 36.sp),
        )
        Text(
            stringResource(R.string.hint_font_sample),
            color = text.copy(alpha = 0.55f),
            style = TextStyle(fontFamily = lyrics, fontWeight = FontWeight.Medium, fontSize = 14.sp),
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/**
 * A small live stage: the background with its own ripples, and a sung word drawn with the
 * current glass and frost, so the switch and the slider show their effect straight away.
 * On the liquid background the word is glass the same way the stage is: cut from the
 * field, its letters painted with the background that is behind it. Elsewhere it is the
 * drawn kind of glass.
 */
@Composable
fun BackgroundPreview(
    mode: BackgroundMode,
    artworkStyle: ArtworkStyle,
    palette: StagePalette,
    art: Bitmap?,
    pools: Float,
    rippleStrength: Float,
    glass: Float,
    frost: Float,
    lyricFont: LyricFont,
    reduceMotion: Boolean,
) {
    val clock = remember { BackgroundClock() }
    val ripples = remember { RippleEmitter() }
    val stage = remember(mode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && mode == BackgroundMode.LIQUID) {
            val f = LiquidGlassField()
            f to (LiquidGlassBody(f) as StageGlassField)
        } else {
            null
        }
    }
    LaunchedEffect(Unit) {
        val rnd = Random(7)
        var n = 0
        while (true) {
            ripples.emit(Ripple(0.15f + rnd.nextFloat() * 0.7f, 0.2f + rnd.nextFloat() * 0.6f, 0.7f + rnd.nextFloat() * 0.3f), clock.seconds())
            n++
            delay(900L + rnd.nextLong(700L))
        }
    }
    val measurer = rememberTextMeasurer()
    val family = remember(lyricFont) { StageFonts.lyrics(lyricFont) }
    val kept = remember(family) { PreviewText() }
    val text = Color(palette.text)
    val hl = lerp(text, Color(palette.accents.first()), 0.85f)
    // read as state inside the draw block, so every change of the switch and the slider
    // redraws the preview for sure, including the trip back to solid (the glass off)
    val glassNow = rememberUpdatedState(glass)
    val frostNow = rememberUpdatedState(frost)

    Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp))) {
        StageBackground(
            mode, palette, art, ripples, clock, reduceMotion,
            animate = true, black = false, modifier = Modifier.fillMaxSize(),
            pools = pools, rippleStrength = rippleStrength,
            field = stage?.first,
            artworkStyle = artworkStyle,
        )
        Canvas(Modifier.fillMaxSize()) {
            // measured once per width: the glass keeps a height map per layout, so the
            // layouts must stay the same objects from frame to frame
            if (kept.width != size.width) {
                fun style(sp: Float) = TextStyle(fontFamily = family, fontWeight = FontWeight.Black, fontSize = sp.sp, letterSpacing = (-0.01).em)
                var sp = 46f
                var s0 = measurer.measure("Never gonna", style(sp))
                var w0 = measurer.measure("give", style(sp))
                val total = s0.size.width + sp.sp.toPx() * 0.28f + w0.size.width
                if (total > size.width * 0.88f) {
                    sp *= size.width * 0.88f / total
                    s0 = measurer.measure("Never gonna", style(sp))
                    w0 = measurer.measure("give", style(sp))
                }
                kept.width = size.width
                kept.sp = sp
                kept.sung = s0
                kept.word = w0
            }
            val sp = kept.sp
            val sung = kept.sung ?: return@Canvas
            val word = kept.word ?: return@Canvas
            val px = sp.sp.toPx()
            val gap = px * 0.28f
            val shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 12f)
            val y = (size.height - sung.size.height) / 2f
            val x = (size.width - (sung.size.width + gap + word.size.width)) / 2f
            val body = stage?.second?.takeIf { it.brush != null }
            if (body != null && glassNow.value > 0.01f) {
                // glass cut from the field: the letters bend it, as on the stage
                drawGlassWordPass(body, 0, sung, Offset(x, y), glassNow.value, text, null, frostNow.value, px, sung = true)
                drawGlassWordPass(body, 1, word, Offset(x + sung.size.width + gap, y), glassNow.value, hl, hl, frostNow.value, px, sung = true)
            } else {
                drawGlassText(sung, text, Offset(x, y), 1f, shadow, glassNow.value, frostNow.value, px)
                drawGlassText(word, hl, Offset(x + sung.size.width + gap, y), 1f, shadow, glassNow.value, frostNow.value, px)
            }
        }
    }
}

/** The preview's two measured pieces of text, kept between frames. */
private class PreviewText {
    var width = -1f
    var sp = 46f
    var sung: androidx.compose.ui.text.TextLayoutResult? = null
    var word: androidx.compose.ui.text.TextLayoutResult? = null
}
