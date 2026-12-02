package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.AttentionReaction
import java.time.LocalDate

/** Choisit l'attention du jour parmi celles qui conviennent, sans répéter les dernières. Pur et déterministe. */
object AttentionPicker {
    /** Nombre de jours pendant lesquels une attention ne revient pas (sauf si le choix est plus petit). */
    const val NO_REPEAT_DAYS = 30

    /** Une attention au retour mitigé ne revient pas avant ce délai. */
    const val MISSED_NO_REPEAT_DAYS = 180

    /** Les attentions des [NO_REPEAT_DAYS] jours avant [today] : elles ne reviennent pas. */
    fun recentIds(
        log: List<AttentionLogEntry>,
        today: LocalDate,
    ): Set<Int> = idsSince(log, today, NO_REPEAT_DAYS) { true }

    /**
     * Les attentions au retour mitigé des [MISSED_NO_REPEAT_DAYS] jours avant [today] : évitées tant qu'il reste mieux.
     * Un geste passé inaperçu ne dit rien du goût de l'autre : il suit la règle commune.
     */
    fun lukewarmIds(
        log: List<AttentionLogEntry>,
        today: LocalDate,
    ): Set<Int> = idsSince(log, today, MISSED_NO_REPEAT_DAYS) { it.reaction == AttentionReaction.MEH }

    private fun idsSince(
        log: List<AttentionLogEntry>,
        today: LocalDate,
        days: Int,
        keep: (AttentionLogEntry) -> Boolean,
    ): Set<Int> =
        log
            .filter { it.date < today && it.date >= today.minusDays(days.toLong()) && keep(it) }
            .mapTo(mutableSetOf()) { it.attentionId }

    /**
     * Identifiant, pris dans [eligibleIds], de l'attention d'[date]. Le même jour donne toujours le même résultat tant
     * que [eligibleIds] et [recentIds] ne changent pas ; [skip] écarte en plus des identifiants (« Autre idée »).
     * [avoid] (attentions au retour mitigé) n'est écarté que s'il reste autre chose.
     */
    fun pick(
        date: LocalDate,
        eligibleIds: List<Int>,
        recentIds: Collection<Int>,
        skip: Collection<Int> = emptyList(),
        avoid: Collection<Int> = emptyList(),
    ): Int {
        require(eligibleIds.isNotEmpty()) { "Aucune attention ne convient" }
        val size = eligibleIds.size
        val start = Math.floorMod(date.toEpochDay() * MULTIPLIER, size.toLong()).toInt()
        val order = (0 until size).map { (start + it) % size }
        val excluded = recentIds.toSet() + skip.toSet()
        // Si tout est exclu (petit choix, beaucoup d'« autres idées »), on accepte une répétition plutôt que rien.
        val index =
            order.firstOrNull { eligibleIds[it] !in excluded && eligibleIds[it] !in avoid }
                ?: order.firstOrNull { eligibleIds[it] !in excluded }
                ?: start
        return eligibleIds[index]
    }

    // Brasse les jours consécutifs pour que deux jours de suite ne proposent pas deux idées voisines de la banque.
    private const val MULTIPLIER = 7_919L
}
