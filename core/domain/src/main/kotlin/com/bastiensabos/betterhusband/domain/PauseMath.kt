package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.PausePeriod
import java.time.LocalDate

/** Le mode pause : calculs purs. */
object PauseMath {
    /** Durées proposées, en jours : une semaine, deux semaines, un mois. Une pause s'arrête toujours d'elle-même. */
    val PRESET_DAYS = listOf(ONE_WEEK, TWO_WEEKS, ONE_MONTH)

    private const val ONE_WEEK = 7L
    private const val TWO_WEEKS = 14L
    private const val ONE_MONTH = 30L

    /** Une pause de [days] jours à partir d'aujourd'hui compris. */
    fun start(
        today: LocalDate,
        days: Long,
    ): PausePeriod = PausePeriod(startedOn = today, until = today.plusDays(days - 1))

    /** La pause en cours ce jour-là, ou `null`. */
    fun active(
        periods: List<PausePeriod>,
        today: LocalDate,
    ): PausePeriod? = periods.filter { !today.isBefore(it.startedOn) && !today.isAfter(it.until) }.maxByOrNull { it.until }

    /**
     * Reprendre aujourd'hui : la pause s'arrête hier, ou disparaît si elle commençait aujourd'hui (`null`). Aujourd'hui
     * redevient un jour comme les autres.
     */
    fun resumed(
        period: PausePeriod,
        today: LocalDate,
    ): PausePeriod? = if (!period.startedOn.isBefore(today)) null else period.copy(until = minOf(period.until, today.minusDays(1)))

    /** Les jours de pause jusqu'à [today] inclus : ils ne comptent pas dans la série, mais ne la brisent pas non plus. */
    fun pausedDays(
        periods: List<PausePeriod>,
        today: LocalDate,
    ): Set<LocalDate> =
        periods
            .flatMap { period ->
                generateSequence(period.startedOn) { it.plusDays(1) }
                    .takeWhile { !it.isAfter(minOf(period.until, today)) }
                    .toList()
            }.toSet()

    /**
     * Les pauses qui ne servent plus : elles finissent avant le jour où la série s'est brisée, donc n'enjambent plus
     * rien. On les efface plutôt que de garder un historique de ses retraits.
     */
    fun obsolete(
        periods: List<PausePeriod>,
        doneDays: Set<LocalDate>,
        today: LocalDate,
    ): List<PausePeriod> {
        val paused = pausedDays(periods, today)
        var day = if (today in doneDays || today in paused) today else today.minusDays(1)
        while (day in doneDays || day in paused) day = day.minusDays(1)
        // [day] a brisé la série : une pause finie avant lui ne compte plus.
        return periods.filter { it.until.isBefore(day) }
    }

    /**
     * Les attentions tirées pendant une pause et jamais faites n'ont pas été vues : elles ne doivent ni compter comme
     * récentes ni priver le tirage d'après.
     */
    fun withoutUnseen(
        log: List<AttentionLogEntry>,
        periods: List<PausePeriod>,
        today: LocalDate,
    ): List<AttentionLogEntry> {
        val paused = pausedDays(periods, today)
        return log.filterNot { !it.done && it.date in paused }
    }
}
