package com.lyricstage.core

import com.lyricstage.core.stage.Scene
import com.lyricstage.core.stage.SongScenes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SongScenesTest {
    @Test fun curatedSongsMatchThroughMessyTitles() {
        assertEquals(Scene.VHS_80S, SongScenes.match("Never Gonna Give You Up (Remastered 2022)", "Rick Astley", null))
        assertEquals(Scene.RACING, SongScenes.match("Lose My Mind (feat. Doja Cat)", "Don Toliver, Doja Cat", "F1 The Album"))
        assertEquals(Scene.GEMS, SongScenes.match("Sapphire", "Ed Sheeran", "Play"))
        assertEquals(Scene.FOG, SongScenes.match("Dracula", "Tame Impala & JENNIE", null))
    }

    @Test fun anotherArtistsSongOfTheSameNameIsNotCurated() {
        // "Yellow" by someone else is not Coldplay's
        assertNull(SongScenes.match("Yellow", "Some Band", null))
    }

    @Test fun albumAndSoundtrackRules() {
        assertEquals(Scene.RACING, SongScenes.match("Underdog", "Roddy Ricch", "F1 The Album"))
        assertEquals(Scene.SNOW, SongScenes.match("Some Song", "Someone", "A Very Merry Christmas"))
    }

    @Test fun titleKeywordsOnWholeWords() {
        assertEquals(Scene.RAIN, SongScenes.match("Dancing in the Rain", "Someone", null))
        assertEquals(Scene.STARFIELD, SongScenes.match("Under the Stars", "Someone", null))
        // "Raindrop" is not "rain"; "Starboy" by another artist is not a star word
        assertNull(SongScenes.match("Raindrop", "Someone", null))
    }

    @Test fun ordinarySongsGetNoScene() {
        assertNull(SongScenes.match("Lush Life", "Zara Larsson", "So Good"))
        assertNull(SongScenes.match("Copines", "Aya Nakamura", "Nakamura"))
    }
}
