package com.bastiensabos.betterhusband.domain.model

import java.time.LocalDate

/** Rythme d'un rituel : un petit rendez-vous à deux, chaque jour ou chaque semaine. */
enum class RitualRhythm {
    DAILY,
    WEEKLY,
}

/** Un rituel du couple (« un câlin de six secondes au retour »). Pas de série ni de compteur : on coche, c'est tout. */
data class Ritual(
    val id: Long = 0,
    val title: String,
    val rhythm: RitualRhythm,
    val createdOn: LocalDate,
    /** Dernier jour où il a été fait ; `null` s'il ne l'a jamais été (ou a été décoché). */
    val lastDoneOn: LocalDate? = null,
) {
    companion object {
        /** Un titre court : il s'affiche sur l'accueil. */
        const val MAX_TITLE_LENGTH = 120
    }
}
