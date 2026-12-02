package com.bastiensabos.betterhusband.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** « Quand l'autre est malade » : calculs purs. */
object CareMath {
    /** Au-delà, le mode s'arrête de lui-même : il ne reste pas allumé parce qu'on a oublié de l'éteindre. */
    const val MAX_DAYS = 14L

    fun isActive(
        since: LocalDate?,
        today: LocalDate,
    ): Boolean = since != null && !since.isAfter(today) && ChronoUnit.DAYS.between(since, today) < MAX_DAYS

    /**
     * Les [count] gestes à montrer : un ordre propre à ce jour, puis on avance de [count] à chaque « D'autres idées ».
     * Le même jour et la même page donnent toujours les mêmes gestes.
     */
    fun gestures(
        bank: List<String>,
        today: LocalDate,
        page: Int,
        count: Int,
    ): List<String> {
        if (bank.isEmpty()) return emptyList()
        val order = bank.shuffled(Random(today.toEpochDay()))
        return List(minOf(count, order.size)) { order[(page * count + it).mod(order.size)] }
    }
}
