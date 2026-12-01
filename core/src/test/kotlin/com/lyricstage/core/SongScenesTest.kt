package com.lyricstage.core

import com.lyricstage.core.stage.Scene
import com.lyricstage.core.stage.SongScenes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongScenesTest {
    private fun scene(title: String, artist: String, album: String? = null) = SongScenes.match(title, artist, album)?.scene

    @Test fun curatedSongsMatchThroughMessyTitles() {
        assertEquals(Scene.RICKROLL, scene("Never Gonna Give You Up (Remastered 2022)", "Rick Astley"))
        assertEquals(Scene.RACING, scene("Lose My Mind (feat. Doja Cat)", "Don Toliver, Doja Cat", "F1 The Album"))
        assertEquals(Scene.GEMS, scene("Sapphire", "Ed Sheeran", "Play"))
        assertEquals(Scene.FOG, scene("Dracula", "Tame Impala & JENNIE"))
    }

    @Test fun famousVideosHaveTheirOwnScenes() {
        assertEquals(Scene.SKETCH, scene("Take On Me", "a-ha"))
        assertEquals(Scene.TILES, scene("Billie Jean", "Michael Jackson"))
        assertEquals(Scene.LIGHTBOX, scene("Hotline Bling", "Drake"))
        assertEquals(Scene.SPOTLIGHTS, scene("Bohemian Rhapsody - Remastered 2011", "Queen"))
        assertEquals(Scene.DISCO, scene("September", "Earth, Wind & Fire"))
        assertEquals(Scene.BIRDS, scene("BIRDS OF A FEATHER", "Billie Eilish"))
    }

    @Test fun cricketAndFootball() {
        assertEquals(Scene.CRICKET, scene("De Ghuma Ke", "Shankar-Ehsaan-Loy"))
        assertEquals(Scene.CRICKET, scene("Some Song", "Someone", "IPL Anthems"))
        assertEquals(Scene.FOOTBALL, scene("Waka Waka (This Time for Africa)", "Shakira"))
        assertEquals(Scene.FOOTBALL, scene("Seven Nation Army", "The White Stripes"))
        assertEquals(Scene.FOOTBALL, scene("Some Song", "Someone", "FIFA World Cup 2026"))
    }

    @Test fun anotherArtistsSongOfTheSameNameIsNotCurated() {
        assertNull(scene("Yellow", "Some Band"))
    }

    @Test fun indianAnthemAndPatrioticSongs() {
        assertEquals(Scene.INDIA, scene("Jana Gana Mana", "Lata Mangeshkar"))
        assertEquals(Scene.INDIA, scene("जन गण मन", "Various"))
        assertEquals(Scene.INDIA, scene("Vande Mataram (From \"Fighter\")", "Vishal-Shekhar"))
        assertEquals(Scene.INDIA, scene("Sare Jahan Se Accha", "Someone"))
        assertEquals(Scene.INDIA, scene("Teri Mitti", "B Praak", "Kesari"))
        assertEquals(Scene.INDIA, scene("Some Song", "Someone", "Independence Day Special"))
        assertEquals(Scene.INDIA, scene("National Anthem of India", "Someone"))
    }

    @Test fun otherCountriesGetTheirFlag() {
        val us = SongScenes.match("The Star-Spangled Banner", "Whitney Houston", null)
        assertEquals(Scene.FLAG, us?.scene)
        assertEquals("United States", us?.flag?.country)
        assertEquals("Japan", SongScenes.match("Japan National Anthem", "Someone", null)?.flag?.country)
        assertEquals("France", SongScenes.match("La Marseillaise", "Someone", null)?.flag?.country)
        // a country's name without "anthem" is not an anthem
        assertNull(SongScenes.match("Japan", "Someone", null))
    }

    @Test fun albumAndSoundtrackRules() {
        assertEquals(Scene.RACING, scene("Underdog", "Roddy Ricch", "F1 The Album"))
        assertEquals(Scene.SNOW, scene("Some Song", "Someone", "A Very Merry Christmas"))
    }

    @Test fun titleKeywordsOnWholeWords() {
        assertEquals(Scene.RAIN, scene("Dancing in the Rain", "Someone"))
        assertEquals(Scene.STARFIELD, scene("Under the Stars", "Someone"))
        assertNull(scene("Raindrop", "Someone"))
    }

    @Test fun catalogueCoversEveryScene() {
        val c = SongScenes.catalogue()
        assertEquals(Scene.entries.toList(), c.map { it.scene })
        c.forEach { assertTrue(it.scene.label, it.songs.isNotEmpty() || it.rules.isNotEmpty()) }
        assertTrue(c.first { it.scene == Scene.INDIA }.songs.contains("Jana Gana Mana"))
    }

    @Test fun ordinarySongsGetNoScene() {
        assertNull(scene("Lush Life", "Zara Larsson", "So Good"))
        assertNull(scene("Copines", "Aya Nakamura", "Nakamura"))
    }
}
