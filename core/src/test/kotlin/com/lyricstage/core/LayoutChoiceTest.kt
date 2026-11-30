package com.lyricstage.core

import com.lyricstage.core.stage.LayoutChoice
import com.lyricstage.core.stage.TemplateId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutChoiceTest {
    private val all = TemplateId.entries.toSet()

    @Test fun autoShowsNothingPicked() {
        assertTrue(LayoutChoice.picked(null, all).isEmpty())
        assertTrue(LayoutChoice.picked(null, emptySet()).isEmpty())
    }

    @Test fun firstPickFromAutoLocksThatLayout() {
        val (t, pool) = LayoutChoice.toggle(null, all, TemplateId.ZOOM)
        assertEquals(TemplateId.ZOOM, t)
        assertEquals(setOf(TemplateId.ZOOM), LayoutChoice.picked(t, pool))
    }

    @Test fun secondPickRotatesBoth() {
        val (t, pool) = LayoutChoice.toggle(TemplateId.ZOOM, all, TemplateId.STAMP)
        assertNull(t)
        assertEquals(setOf(TemplateId.ZOOM, TemplateId.STAMP), pool)
    }

    @Test fun unpickingDownToOneLocksAndToNoneIsAuto() {
        val (t1, p1) = LayoutChoice.toggle(null, setOf(TemplateId.ZOOM, TemplateId.STAMP), TemplateId.STAMP)
        assertEquals(TemplateId.ZOOM, t1)
        val (t2, p2) = LayoutChoice.toggle(t1, p1, TemplateId.ZOOM)
        assertNull(t2)
        assertEquals(all, p2)
        assertTrue(LayoutChoice.picked(t2, p2).isEmpty())
    }

    @Test fun anOldLockShowsAsThatPick() {
        assertEquals(setOf(TemplateId.FLOW), LayoutChoice.picked(TemplateId.FLOW, setOf(TemplateId.STACK)))
    }
}
