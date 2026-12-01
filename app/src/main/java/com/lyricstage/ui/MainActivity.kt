package com.lyricstage.ui

import android.os.Bundle
import kotlinx.coroutines.launch
import com.lyricstage.R
import android.widget.Toast
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lyricstage.LyricStageApp
import com.lyricstage.media.NotificationAccess
import com.lyricstage.ui.debug.LyricsListScreen
import com.lyricstage.ui.debug.NowPlayingDebugScreen
import com.lyricstage.ui.theme.LyricStageTheme
import com.lyricstage.background.TiltLightEffect

enum class Screen { STAGE, SETTINGS, ABOUT, LOOK, PLAYBACK, DATA, SPOTIFY, DEVELOPER, DEBUG_NOW_PLAYING, DEBUG_LYRICS, SCENE_SONGS }

class MainActivity : ComponentActivity() {
    private val container get() = (application as LyricStageApp).container
    private val accessGranted = mutableStateOf(false)
    private val systemReduceMotion = mutableStateOf(false)
    private val systemHighContrast = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleSpotify(intent)
        setContent {
            LyricStageTheme {
                val vm: StageViewModel = viewModel { StageViewModel(container) }
                App(vm, accessGranted.value, systemReduceMotion.value, systemHighContrast.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSpotify(intent)
    }

    /** Finishes Spotify sign-in when the browser hands the redirect back to the app. */
    private fun handleSpotify(intent: Intent?) {
        val uri = intent?.data
        if (!container.spotify.isCallback(uri)) return
        setIntent(Intent(this, MainActivity::class.java))
        container.appScope.launch {
            val ok = container.spotify.complete(uri!!)
            Toast.makeText(this@MainActivity, if (ok) R.string.spotify_linked else R.string.spotify_link_failed, Toast.LENGTH_SHORT).show()
            if (ok) container.librarySync.syncNow()
        }
    }

    override fun onStart() {
        super.onStart()
        refreshAccess()
    }

    override fun onResume() {
        super.onResume()
        // the user may have just granted access in system settings
        refreshAccess()
        systemReduceMotion.value = container.settings.systemReducesMotion()
        systemHighContrast.value = container.settings.systemHighContrast()
    }

    override fun onStop() {
        super.onStop()
        // the session tracker keeps listening: callbacks only fire as songs change, and
        // because the view model's flows stay eager the lyrics, palette and layouts for a
        // song switched to while away are already waiting when the app comes back. Nothing
        // renders with the window gone; Compose stops asking for frames.
    }

    private fun refreshAccess() {
        val granted = NotificationAccess.isGranted(this)
        accessGranted.value = granted
        // access turned off in system settings: stop listening, so it starts cleanly when given back
        if (granted) container.sessions.start() else container.sessions.stop()
    }
}

@Composable
private fun App(vm: StageViewModel, accessGranted: Boolean, systemReduceMotion: Boolean, systemHighContrast: Boolean) {
    // one switch and one slider make the lyrics and every screen glass together; the
    // screens around the stage then sit on the stage's own background, dimmed. Battery
    // saver and the phone's high-contrast text both turn the glass off
    val settings by vm.settings.collectAsStateWithLifecycle()
    val palette by vm.palette.collectAsStateWithLifecycle()
    val np by vm.nowPlaying.collectAsStateWithLifecycle()
    val glass = GlassStyle(settings.glassOn && !settings.batterySaver && !systemHighContrast, settings.frost)
    val calm = settings.reduceMotion || systemReduceMotion
    // Without notification access no player can be seen and no lyrics would ever come, which
    // would look like a bug: show onboarding again. Also when the setting reads as on but
    // Android still refuses the sessions (the listener not connected yet after an update).
    val denied by vm.sessions.accessDenied.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.STAGE) }
    val onboarding = !accessGranted || denied
    BackHandler(enabled = !onboarding && screen != Screen.STAGE) {
        screen = if (screen == Screen.SETTINGS) Screen.STAGE else Screen.SETTINGS
    }
    // the light on the glass follows the phone's tilt, with glass on and motion allowed
    TiltLightEffect(glass.on && !calm)
    CompositionLocalProvider(LocalGlass provides glass) {
        if (onboarding) {
            GlassBackdrop(settings, palette, null, calm) { OnboardingScreen() }
        } else if (screen == Screen.STAGE) {
            StageScreen(vm, systemReduceMotion, onOpenSettings = { screen = Screen.SETTINGS })
        } else {
            GlassBackdrop(settings, palette, np?.art, calm) {
                when (screen) {
                    Screen.STAGE -> Unit
                    Screen.SETTINGS -> SettingsScreen(vm, systemReduceMotion, onBack = { screen = Screen.STAGE }, onOpen = { screen = it })
                    Screen.LOOK -> LookPage(vm, systemReduceMotion, onBack = { screen = Screen.SETTINGS }, onOpen = { screen = it })
                    Screen.SCENE_SONGS -> SceneSongsPage(onBack = { screen = Screen.LOOK })
                    Screen.PLAYBACK -> PlaybackPage(vm, systemReduceMotion, onBack = { screen = Screen.SETTINGS })
                    Screen.DATA -> DataPage(vm, onBack = { screen = Screen.SETTINGS })
                    Screen.SPOTIFY -> SpotifyPage(vm, onBack = { screen = Screen.SETTINGS })
                    Screen.DEVELOPER -> DeveloperPage(vm, onBack = { screen = Screen.SETTINGS }, onOpen = { screen = it })
                    Screen.ABOUT -> AboutScreen(vm, onBack = { screen = Screen.SETTINGS })
                    Screen.DEBUG_NOW_PLAYING -> NowPlayingDebugScreen(vm, onBack = { screen = Screen.SETTINGS })
                    Screen.DEBUG_LYRICS -> LyricsListScreen(vm, onBack = { screen = Screen.SETTINGS })
                }
            }
        }
    }
}
