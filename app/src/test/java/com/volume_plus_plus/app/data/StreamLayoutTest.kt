package com.volume_plus_plus.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StreamLayoutTest {
    private val rows = listOf(
        StreamRow.RING to "ring",
        StreamRow.MEDIA to "media",
        StreamRow.CALL to "call",
    )

    @Test
    fun keepsStockOrderByDefault() {
        assertEquals(listOf("ring", "media", "call"), arrangeStreams(rows, null, emptySet(), false))
    }

    @Test
    fun appliesCustomOrderAndHidesRows() {
        val order = listOf(StreamRow.CALL, StreamRow.MEDIA, StreamRow.RING)
        assertEquals(listOf("call", "media"), arrangeStreams(rows, order, setOf(StreamRow.RING), false))
    }

    @Test
    fun neverHidesMediaNorAnActiveCall() {
        val hidden = StreamRow.entries.toSet()
        assertEquals(listOf("media", "call"), arrangeStreams(rows, null, hidden, true))
    }
}
