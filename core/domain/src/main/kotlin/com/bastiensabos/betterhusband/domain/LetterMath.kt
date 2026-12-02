package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.Letter
import java.time.LocalDate

/** Les lettres pour plus tard : calculs purs. */
object LetterMath {
    /** Choix rapides de la date d'ouverture, en mois. */
    val PRESET_MONTHS = listOf(ONE_MONTH, SIX_MONTHS, ONE_YEAR)

    private const val ONE_MONTH = 1L
    private const val SIX_MONTHS = 6L
    private const val ONE_YEAR = 12L

    /** Par défaut, une lettre s'ouvre dans un an. */
    fun defaultOpenOn(today: LocalDate): LocalDate = today.plusMonths(ONE_YEAR)

    /** Encore fermée et pas encore à sa date : on n'en montre que la date. */
    fun isSealed(
        letter: Letter,
        today: LocalDate,
    ): Boolean = letter.openedOn == null && today.isBefore(letter.openOn)

    /** À sa date (ou après) mais pas encore ouverte. */
    fun isReady(
        letter: Letter,
        today: LocalDate,
    ): Boolean = letter.openedOn == null && !today.isBefore(letter.openOn)

    /** Une date d'ouverture valable : au moins demain, sinon ce ne serait pas « pour plus tard ». */
    fun isValidOpenOn(
        openOn: LocalDate,
        today: LocalDate,
    ): Boolean = openOn.isAfter(today)

    /** Prêtes à ouvrir d'abord, puis scellées (la plus proche en tête), puis ouvertes (la plus récente en tête). */
    fun sorted(
        letters: List<Letter>,
        today: LocalDate,
    ): List<Letter> {
        val ready = letters.filter { isReady(it, today) }.sortedWith(compareBy<Letter> { it.openOn }.thenBy { it.id })
        val sealed = letters.filter { isSealed(it, today) }.sortedWith(compareBy<Letter> { it.openOn }.thenBy { it.id })
        val opened =
            letters.filter { it.openedOn != null }.sortedWith(
                compareByDescending<Letter> { it.openedOn }.thenByDescending { it.id },
            )
        return ready + sealed + opened
    }
}
