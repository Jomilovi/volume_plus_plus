package com.volume_plus_plus.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PanelSurfaceTest {
    @Test
    fun `fraction counts in the stream's own indices`() {
        assertEquals("0/15", volumeLabel(VolumeLabelFormat.FRACTION, 0f, 0, 15))
        assertEquals("15/15", volumeLabel(VolumeLabelFormat.FRACTION, 1f, 0, 15))
        // The call stream starts at 1.
        assertEquals("1/7", volumeLabel(VolumeLabelFormat.FRACTION, 0f, 1, 7))
    }

    @Test
    fun `percentage and off`() {
        assertEquals("50%", volumeLabel(VolumeLabelFormat.PERCENT, 0.5f, 0, 15))
        assertEquals("", volumeLabel(VolumeLabelFormat.OFF, 0.5f, 0, 15))
    }

    @Test
    fun `corner radius is a share of the shortest half side`() {
        assertEquals(27f, cornerRadius(100, 54f, 300f), 0.001f)
        assertEquals(0f, cornerRadius(0, 54f, 300f), 0.001f)
        assertEquals(27f, cornerRadius(150, 54f, 300f), 0.001f)
    }
}
