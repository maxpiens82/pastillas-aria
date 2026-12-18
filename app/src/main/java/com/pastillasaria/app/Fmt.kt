package com.pastillasaria.app

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val ES: Locale = Locale("es", "AR")

fun hhmm(t: LocalTime) = String.format(Locale.US, "%02d:%02d", t.hour, t.minute)
fun hhmm(min: Int) = String.format(Locale.US, "%02d:%02d", (min / 60) % 24, min % 60)

fun dayName(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEEE d/M", ES)).replaceFirstChar { it.titlecase(ES) }

fun dayLabel(d: LocalDate, today: LocalDate = LocalDate.now()): String = when (d) {
    today -> "Hoy"
    today.plusDays(1) -> "Mañana"
    today.minusDays(1) -> "Ayer"
    else -> dayName(d)
}

fun whenLabel(t: LocalDateTime, today: LocalDate = LocalDate.now()) =
    "${dayLabel(t.toLocalDate(), today)} a las ${hhmm(t.toLocalTime())}"

fun durationLabel(from: LocalDateTime, to: LocalDateTime): String {
    val m = Duration.between(from, to).toMinutes().coerceAtLeast(0)
    val d = m / 1440
    val h = (m % 1440) / 60
    val mm = m % 60
    return when {
        d >= 2 -> "$d días"
        d == 1L -> if (h == 0L) "1 día" else "1 día y $h h"
        h >= 1 -> if (mm == 0L) "$h h" else "$h h $mm min"
        else -> "$mm min"
    }
}

fun weekdayName(v: Int): String = DayOfWeek.of(v).getDisplayName(TextStyle.FULL, ES)

fun Long.toLocalDateTime(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())
fun LocalDateTime.toMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun slotLabel(d: Dose) = if (d.phase == 1) (if (d.evening) "de la noche" else "de la mañana") else "del día"
