package com.sajanrana.mrplayer.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrientationResolverTest {
    @Test fun landscape_1920x1080() {
        assertEquals(EffectiveVideoOrientation.LANDSCAPE, OrientationResolver.decide(1920, 1080))
    }
    @Test fun portrait_1080x1920() {
        assertEquals(EffectiveVideoOrientation.PORTRAIT, OrientationResolver.decide(1080, 1920))
    }
    @Test fun landscape_1280x720() {
        assertEquals(EffectiveVideoOrientation.LANDSCAPE, OrientationResolver.decide(1280, 720))
    }
    @Test fun portrait_720x1280() {
        assertEquals(EffectiveVideoOrientation.PORTRAIT, OrientationResolver.decide(720, 1280))
    }
    @Test fun square_is_ambiguous() {
        assertEquals(EffectiveVideoOrientation.AMBIGUOUS, OrientationResolver.decide(1080, 1080))
    }
    @Test fun rotation_90_swaps_dimensions() {
        assertEquals(EffectiveVideoOrientation.LANDSCAPE, OrientationResolver.decide(1080, 1920, 90))
    }
    @Test fun rotation_180_keeps_dimensions() {
        assertEquals(EffectiveVideoOrientation.PORTRAIT, OrientationResolver.decide(1080, 1920, 180))
    }
    @Test fun rotation_270_swaps_dimensions() {
        assertEquals(EffectiveVideoOrientation.LANDSCAPE, OrientationResolver.decide(1080, 1920, 270))
    }
    @Test fun pixel_ratio_matters() {
        assertEquals(EffectiveVideoOrientation.LANDSCAPE, OrientationResolver.decide(1000, 1000, 0, 1.5f))
    }
    @Test fun unknown_size_is_null() {
        assertNull(OrientationResolver.decide(0, 0))
    }
}
