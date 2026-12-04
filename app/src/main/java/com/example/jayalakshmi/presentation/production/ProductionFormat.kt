package com.example.jayalakshmi.presentation.production

import androidx.compose.ui.graphics.Color
import com.example.jayalakshmi.data.LoomEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Soft cream for the loom boxes (between Ivory and SoftBeige). Change here to adjust. */
val LoomBoxColor = Color(0xFFF7F0E4)
val LoomBoxBorder = Color(0xFFE9DDC8)

private val DAY_FMT = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)
private val DAY_YEAR_FMT = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH)
private val FULL_DAY_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
private val STAMP_FMT = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)

/** Monday, 30 Nov – Sunday, 6 Dec */
fun prodWeekRange(start: LocalDate): String =
    "${start.format(DAY_FMT)} – ${start.plusDays(6).format(DAY_FMT)}"

/** Wednesday, 2 Dec (year added only for other years) */
fun prodDayHeader(date: LocalDate): String =
    date.format(if (date.year == LocalDate.now().year) DAY_FMT else DAY_YEAR_FMT)

fun prodFullDay(date: LocalDate): String = date.format(FULL_DAY_FMT)

fun prodStamp(millis: Long): String =
    if (millis <= 0L) ""
    else Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(STAMP_FMT)

// The only place that reads the name/time fields of LoomEntry.
fun prodRecorder(e: LoomEntry): String = e.createdBy.ifBlank { e.updatedBy }.ifBlank { "—" }
fun prodRecordedAt(e: LoomEntry): Long = if (e.createdAt > 0L) e.createdAt else e.updatedAt
fun prodUpdatedBy(e: LoomEntry): String = e.updatedBy
fun prodUpdatedAt(e: LoomEntry): Long = e.updatedAt