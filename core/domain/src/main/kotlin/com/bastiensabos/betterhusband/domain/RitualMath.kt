package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Les rituels : calculs purs. */
object RitualMath {
    /** Fait aujourd'hui (rituel quotidien) ou depuis lundi (rituel de la semaine). */
    fun isDoneFor(
        ritual: Ritual,
        today: LocalDate,
    ): Boolean {
        val last = ritual.lastDoneOn ?: return false
        val periodStart =
            when (ritual.rhythm) {
                RitualRhythm.DAILY -> today
                RitualRhythm.WEEKLY -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }
        return !last.isBefore(periodStart) && !last.isAfter(today)
    }

    /** Ceux du jour d'abord, puis ceux de la semaine ; dans l'ordre où ils ont été ajoutés. */
    fun sorted(rituals: List<Ritual>): List<Ritual> = rituals.sortedWith(compareBy<Ritual> { it.rhythm }.thenBy { it.id })
}
