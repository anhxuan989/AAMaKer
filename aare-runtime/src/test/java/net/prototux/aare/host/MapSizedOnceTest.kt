package net.prototux.aare.host

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Apps that size their map once per session get a new session on a new size (#413). */
class MapSizedOnceTest {
    @Test
    fun onlyTheListedAppsAreRestarted() {
        assertTrue(TemplateQuirks.mapSizedOnce("net.osmand.plus", versionCode = 1L))
        assertTrue(TemplateQuirks.mapSizedOnce("net.osmand", versionCode = 1L))
        assertFalse(TemplateQuirks.mapSizedOnce("app.comaps", versionCode = 1L))
        assertFalse(TemplateQuirks.mapSizedOnce("app.organicmaps", versionCode = 1L))
    }

    @Test
    fun aNewSizeOrDensityNeedsANewSession() {
        val card = SurfaceSize(715, 696, 160)
        assertFalse(mapNeedsNewSession(card, card.copy()))
        assertTrue(mapNeedsNewSession(card, SurfaceSize(1184, 720, 160)))
        assertTrue(mapNeedsNewSession(card, card.copy(dpi = 240)))
    }
}
