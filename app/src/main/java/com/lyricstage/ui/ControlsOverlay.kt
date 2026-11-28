package com.lyricstage.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricstage.R
import com.lyricstage.background.LiquidGlassField
import com.lyricstage.core.clock.PlaybackClock
import com.lyricstage.media.NowPlaying
import com.lyricstage.media.QueueState
import com.lyricstage.settings.StageSettings
import com.lyricstage.ui.theme.Ui
import kotlinx.coroutines.delay

/**
 * Tap-to-show controls. Top: artwork, title, the queue, settings and the layout pills.
 * Bottom, one glass card above the gesture area: seek bar, times, and the transport with
 * shuffle and repeat flanking it, the way a music player lays them out. The card is cut
 * from the same liquid field as the background behind it when the glass switch is on, so
 * it reads as glass lying over the stage; otherwise it is the quiet dark card. On wide
 * screens the card and the header sit in a centred column, not stretched edge to edge.
 */
@Composable
fun ControlsOverlay(
    nowPlaying: NowPlaying,
    clock: PlaybackClock,
    settings: StageSettings,
    accent: Color,
    queue: QueueState?,
    /** The shared liquid field; null leaves the plain card. */
    field: LiquidGlassField?,
    stageSize: IntSize,
    shuffleOn: Boolean,
    /** 0 off, 1 repeat one, 2 repeat all. */
    repeatMode: Int,
    onInteract: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onSettings: () -> Unit,
    onQueue: () -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: (Int) -> Unit,
) {
    val position by produceState(clock.smoothedPositionMs()) {
        while (true) {
            value = clock.smoothedPositionMs()
            delay(200)
        }
    }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = nowPlaying.durationMs ?: 0L
    val art = remember(nowPlaying.art) { nowPlaying.art?.asImageBitmap() }
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val column = if (wide) Modifier.fillMaxWidth().widthIn(max = 620.dp) else Modifier.fillMaxWidth()

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.55f), 0.3f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f))),
    ) {
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .then(column)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // the song itself is on the player card below; up here only the two round
            // glass buttons, the queue on the left and Settings on the right
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (queue != null) {
                    StageGlassButton(Glyph.QUEUE, stringResource(R.string.queue), field, stageSize, settings.frost) { onQueue(); onInteract() }
                }
                Spacer(Modifier.weight(1f))
                StageGlassButton(Glyph.MORE, stringResource(R.string.settings), field, stageSize, settings.frost, onClick = onSettings)
            }
        }

        // the player: one clear pane of glass. The cover on the left; beside it the title,
        // the artist and the seek line with its two times; the transport below, card-wide
        GlassPanel(
            frost = settings.frost,
            corner = 34.dp,
            stageSize = stageSize,
            field = field,
            edge = 18.dp,
            bend = 32.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(column)
                // in immersive mode the nav bar inset is 0; keep clear of the swipe-up gesture zone
                .windowInsetsPadding(WindowInsets.mandatorySystemGestures)
                .padding(start = 12.dp, end = 12.dp, bottom = 20.dp),
        ) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(88.dp).clip(RoundedCornerShape(22.dp)).background(accent), contentAlignment = Alignment.Center) {
                    if (art != null) {
                        Image(art, stringResource(R.string.artwork), contentScale = ContentScale.Crop, modifier = Modifier.size(88.dp))
                    }
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(nowPlaying.title, color = Ui.Text, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(nowPlaying.artist, color = Ui.Text.copy(alpha = 0.78f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (duration > 0) {
                        Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(formatTime(dragging?.let { (it * duration).toLong() } ?: position), color = Ui.Text.copy(alpha = 0.9f), fontSize = 12.sp)
                            GlassSlider(
                                value = dragging ?: (position.toFloat() / duration).coerceIn(0f, 1f),
                                onValueChange = {
                                    dragging = it
                                    onInteract()
                                },
                                accent = Ui.Text,
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                enabled = nowPlaying.canSeek,
                                inactive = Ui.Text.copy(alpha = 0.3f),
                                onValueChangeFinished = {
                                    dragging?.let { onSeek((it * duration).toLong()) }
                                    dragging = null
                                },
                            )
                            Text(formatTime(duration), color = Ui.Text.copy(alpha = 0.9f), fontSize = 12.sp)
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            // the transport, the width of the card: previous, play and next lead; play sits
            // in a brighter disc of glass, shuffle and repeat stay quieter at the sides
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val sideTint = Ui.Text.copy(alpha = 0.65f)
                GlyphButton(
                    Glyph.SHUFFLE,
                    stringResource(if (shuffleOn) R.string.shuffle_on else R.string.shuffle_off),
                    48, if (shuffleOn) accent else sideTint,
                ) { onShuffle(!shuffleOn); onInteract() }
                TransportButton(Transport.PREVIOUS, stringResource(R.string.previous), 52, Color.Transparent, Ui.Text) { onPrevious(); onInteract() }
                val glass = LocalGlass.current
                Box(
                    Modifier
                        .size(60.dp)
                        .then(if (glass.on) Modifier.glassSurface(CircleShape, glass, bright = 0.6f) else Modifier.clip(CircleShape).background(Ui.Text.copy(alpha = 0.14f)))
                        .clickable(role = Role.Button) { onPlayPause(); onInteract() },
                    contentAlignment = Alignment.Center,
                ) {
                    TransportIcon(
                        if (nowPlaying.isPlaying) Transport.PAUSE else Transport.PLAY,
                        stringResource(if (nowPlaying.isPlaying) R.string.pause else R.string.play),
                        Ui.Text, 32,
                    )
                }
                TransportButton(Transport.NEXT, stringResource(R.string.next), 52, Color.Transparent, Ui.Text) { onNext(); onInteract() }
                GlyphButton(
                    if (repeatMode == 1) Glyph.REPEAT_ONE else Glyph.REPEAT,
                    stringResource(when (repeatMode) { 1 -> R.string.repeat_one; 2 -> R.string.repeat_all; else -> R.string.repeat_off }),
                    48, if (repeatMode != 0) accent else sideTint,
                ) { onRepeat(if (repeatMode == 0) 2 else if (repeatMode == 2) 1 else 0); onInteract() }
            }
            }
        }
    }
}

/** A round glass button over the stage: the field behind it, bent at its rim. */
@Composable
fun StageGlassButton(
    glyph: Glyph,
    description: String,
    field: LiquidGlassField?,
    stageSize: IntSize,
    frost: Float,
    modifier: Modifier = Modifier,
    dim: Float = 0f,
    onClick: () -> Unit,
) {
    GlassPanel(
        frost = frost,
        corner = 24.dp,
        stageSize = stageSize,
        field = field,
        fallback = Color.Black.copy(alpha = 0.35f),
        edge = 12.dp,
        bend = 14.dp,
        dim = 0.05f + dim,
        lift = 0.10f,
        modifier = modifier.size(48.dp),
    ) {
        Box(Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
            DrawnIcon(glyph, description, Ui.Text, 22)
        }
    }
}

@Composable
private fun TransportButton(kind: Transport, description: String, sizeDp: Int, background: Color, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(sizeDp.dp).clip(CircleShape).background(background).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TransportIcon(kind, description, tint, if (sizeDp > 50) 34 else 28)
    }
}

/** A round button showing one of the line glyphs: shuffle, repeat and their kin. */
@Composable
private fun GlyphButton(glyph: Glyph, description: String, sizeDp: Int, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(sizeDp.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        DrawnIcon(glyph, description, tint, if (sizeDp > 60) 24 else 20)
    }
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
