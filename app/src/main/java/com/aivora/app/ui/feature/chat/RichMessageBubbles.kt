package com.aivora.app.ui.feature.chat

import com.aivora.app.data.ClockFormat

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EventDayFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
private val DayFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

/** Short event time like "Sat, Oct 24 · 7:30 PM"; falls back to the raw string. */
internal fun formatEventStart(iso: String): String = runCatching {
    val at = Instant.parse(iso).atZone(ZoneId.systemDefault())
    "${EventDayFmt.format(at)} · ${ClockFormat.format(at)}"
}.getOrDefault(iso)

/** Presence subtitle from an ISO last-seen timestamp (Today / Yesterday / date). */
internal fun formatLastSeen(iso: String): String = runCatching {
    val zoned = Instant.parse(iso).atZone(ZoneId.systemDefault())
    val today = LocalDate.now(zoned.zone)
    // Compact so chat header stays one line next to call/video (Figma Contact controls).
    when (zoned.toLocalDate()) {
        today -> "last seen today at ${com.aivora.app.data.ClockFormat.format(zoned)}"
        today.minusDays(1) -> "last seen yesterday at ${com.aivora.app.data.ClockFormat.format(zoned)}"
        else -> "last seen ${DayFmt.format(zoned)}"
    }
}.getOrDefault("")

