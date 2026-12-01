package com.lyricstage.background

import com.lyricstage.background.scenes.ALBUM_ART_AGSL
import com.lyricstage.background.scenes.BEACH_AGSL
import com.lyricstage.background.scenes.BIRDS_AGSL
import com.lyricstage.background.scenes.CRICKET_AGSL
import com.lyricstage.background.scenes.DISCO_AGSL
import com.lyricstage.background.scenes.EMBERS_AGSL
import com.lyricstage.background.scenes.FIREFLIES_AGSL
import com.lyricstage.background.scenes.FLOOR_AGSL
import com.lyricstage.background.scenes.FOOTBALL_AGSL
import com.lyricstage.background.scenes.GEMS_AGSL
import com.lyricstage.background.scenes.GRAVEYARD_AGSL
import com.lyricstage.background.scenes.INDIA_AGSL
import com.lyricstage.background.scenes.LIGHTBOX_AGSL
import com.lyricstage.background.scenes.PETALS_AGSL
import com.lyricstage.background.scenes.RACING_AGSL
import com.lyricstage.background.scenes.RAIN_AGSL
import com.lyricstage.background.scenes.RETRO80S_AGSL
import com.lyricstage.background.scenes.RICKROLL_AGSL
import com.lyricstage.background.scenes.SCENE_COMMON
import com.lyricstage.background.scenes.SKETCH_AGSL
import com.lyricstage.background.scenes.SNOW_AGSL
import com.lyricstage.background.scenes.SPACE_AGSL
import com.lyricstage.background.scenes.STAGE_AGSL
import com.lyricstage.background.scenes.SUNRISE_AGSL
import com.lyricstage.background.scenes.SYNTHWAVE_AGSL
import com.lyricstage.background.scenes.FLAG_AGSL
import com.lyricstage.core.stage.Scene

/** The full shader source of a scene: the shared kit, then the scene itself. */
internal fun sceneSource(scene: Scene): String = SCENE_COMMON + when (scene) {
    Scene.RACING -> RACING_AGSL
    Scene.VHS_80S -> RETRO80S_AGSL
    Scene.SYNTHWAVE -> SYNTHWAVE_AGSL
    Scene.RAIN -> RAIN_AGSL
    Scene.SNOW -> SNOW_AGSL
    Scene.PETALS -> PETALS_AGSL
    Scene.FIREFLIES -> FIREFLIES_AGSL
    Scene.GEMS -> GEMS_AGSL
    Scene.STARFIELD -> SPACE_AGSL
    Scene.EMBERS -> EMBERS_AGSL
    Scene.DISCO -> DISCO_AGSL
    Scene.WAVES -> BEACH_AGSL
    Scene.FOG -> GRAVEYARD_AGSL
    Scene.ALBUM_ART -> ALBUM_ART_AGSL
    Scene.SKETCH -> SKETCH_AGSL
    Scene.TILES -> FLOOR_AGSL
    Scene.LIGHTBOX -> LIGHTBOX_AGSL
    Scene.SPOTLIGHTS -> STAGE_AGSL
    Scene.BIRDS -> BIRDS_AGSL
    Scene.SUNRAYS -> SUNRISE_AGSL
    Scene.FLAG -> FLAG_AGSL
    Scene.INDIA -> INDIA_AGSL
    Scene.RICKROLL -> RICKROLL_AGSL
    Scene.CRICKET -> CRICKET_AGSL
    Scene.FOOTBALL -> FOOTBALL_AGSL
}
