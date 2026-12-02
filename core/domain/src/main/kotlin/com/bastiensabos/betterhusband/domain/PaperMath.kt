package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.Paper
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Les papiers et échéances : calculs purs. */
object PaperMath {
    /** Un mois avant, une semaine avant, le jour même : de quoi prendre rendez-vous ou résilier à temps. */
    val REMINDER_OFFSETS_DAYS = listOf(MONTH_BEFORE, WEEK_BEFORE, 0)

    private const val MONTH_BEFORE = 30
    private const val WEEK_BEFORE = 7

    /** Négatif quand l'échéance est passée. */
    fun daysUntil(
        paper: Paper,
        today: LocalDate,
    ): Long = ChronoUnit.DAYS.between(today, paper.dueOn)

    /** Les plus proches d'abord, celles en retard en tête. */
    fun sorted(papers: List<Paper>): List<Paper> = papers.sortedWith(compareBy<Paper> { it.dueOn }.thenBy { it.id })

    /**
     * Réglé : un papier annuel revient à sa prochaine date à venir (au moins un an plus tard, davantage s'il avait
     * plusieurs années de retard) ; un papier ponctuel n'a plus de suite (`null`).
     */
    fun afterHandled(
        paper: Paper,
        today: LocalDate,
    ): Paper? {
        if (!paper.yearly) return null
        var next = paper.dueOn.plusYears(1)
        while (next.isBefore(today)) next = next.plusYears(1)
        return paper.copy(dueOn = next)
    }
}
