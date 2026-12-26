package com.volume_plus_plus.app.data

/** A stream row of the expanded panel that the user can reorder or hide. */
enum class StreamRow { MEDIA, CALL, RING, NOTIFICATION, ALARM }

/**
 * Applies the user's order and visibility to a skin's rows. With no custom [order] the skin keeps
 * its stock order. Media is never hidden (the volume keys drive it), nor is Call during a call.
 */
fun <T> arrangeStreams(
    rows: List<Pair<StreamRow, T>>,
    order: List<StreamRow>?,
    hidden: Set<StreamRow>,
    callActive: Boolean,
): List<T> {
    val visible = rows.filter { (row, _) ->
        row !in hidden || row == StreamRow.MEDIA || (callActive && row == StreamRow.CALL)
    }
    val sorted = if (order == null) visible else visible.sortedBy { order.indexOf(it.first) }
    return sorted.map { it.second }
}
