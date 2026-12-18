package com.pastillasaria.app

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class Slot { MORNING, EVENING }

data class Config(
    val startDate: LocalDate,
    val startSlot: Slot,
    val morning: LocalTime,
    /** Días (1 = lunes … 7 = domingo) de la última fase. */
    val weekdays: List<Int>,
)

data class Dose(val index: Int, val phase: Int, val time: LocalDateTime, val evening: Boolean)

data class Phase(val number: Int, val title: String, val detail: String, val emoji: String)

const val MEDICINE = "Ocladerm 16 mg"

val PHASES = listOf(
    Phase(1, "Cada 12 horas", "½ pastilla a la mañana y ½ a la noche, durante 15 días", "🌗"),
    Phase(2, "Una vez por día", "½ pastilla por día, a la mañana, durante 7 días", "☀️"),
    Phase(3, "Día por medio", "½ pastilla cada 48 horas, durante 7 días", "📆"),
    Phase(4, "Dos veces por semana", "½ pastilla 2 días por semana, durante 15 días", "🗓️"),
)

enum class Status { GIVEN, DUE, LATE, MISSED, UPCOMING }

object Schedule {

    /** Arma todas las tomas del tratamiento según la receta. */
    fun build(c: Config): List<Dose> {
        val out = mutableListOf<Dose>()

        // Fase 1: cada 12 h, 15 días = 30 tomas
        var evening = c.startSlot == Slot.EVENING
        var t = c.startDate.atTime(c.morning).let { if (evening) it.plusHours(12) else it }
        repeat(30) {
            out += Dose(out.size, 1, t, evening)
            t = t.plusHours(12)
            evening = !evening
        }

        // Fase 2: cada 24 h, 7 días, a la hora de la mañana
        val last1 = out.last().time
        var m = last1.toLocalDate().atTime(c.morning)
        while (m.isBefore(last1.plusHours(12))) m = m.plusDays(1)
        repeat(7) {
            out += Dose(out.size, 2, m, false)
            m = m.plusDays(1)
        }

        // Fase 3: cada 48 h
        var p3 = out.last().time.plusDays(2)
        repeat(4) {
            out += Dose(out.size, 3, p3, false)
            p3 = p3.plusDays(2)
        }

        // Fase 4: 2 veces por semana, 15 días, en los días elegidos
        val last3 = out.last().time.toLocalDate()
        val days = c.weekdays.ifEmpty { listOf(1, 4) }
        for (i in 2..16) {
            val day = last3.plusDays(i.toLong())
            if (day.dayOfWeek.value in days) out += Dose(out.size, 4, day.atTime(c.morning), false)
        }
        return out
    }

    fun status(doses: List<Dose>, i: Int, given: Map<Int, Long>, now: LocalDateTime): Status {
        if (given.containsKey(i)) return Status.GIVEN
        val d = doses[i]
        if (d.time.isAfter(now)) return Status.UPCOMING
        val next = doses.getOrNull(i + 1)
        if (next != null && !next.time.isAfter(now)) return Status.MISSED
        val mins = Duration.between(d.time, now).toMinutes()
        if (next == null && mins > 24 * 60) return Status.MISSED
        return if (mins > 60) Status.LATE else Status.DUE
    }

    /** La toma que hay que mostrar en grande: la que toca ahora, o la próxima. */
    fun focus(doses: List<Dose>, given: Map<Int, Long>, now: LocalDateTime): Int? {
        for (i in doses.indices) {
            val s = status(doses, i, given, now)
            if (s == Status.DUE || s == Status.LATE) return i
        }
        for (i in doses.indices) {
            if (status(doses, i, given, now) == Status.UPCOMING) return i
        }
        return null
    }
}
