package com.bastiensabos.betterhusband.domain.model

import java.time.LocalDate

/**
 * Un papier du foyer qui arrive à échéance (assurance, impôts, contrôle technique, passeport, abonnement). Si [yearly],
 * il revient chaque année : le marquer réglé le repousse d'un an.
 */
data class Paper(
    val id: Long = 0,
    val title: String,
    val dueOn: LocalDate,
    val yearly: Boolean = false,
    /** Ce qu'il faut savoir le jour venu (« contrat chez … », « dossier dans le tiroir »), vide sinon. */
    val note: String = "",
) {
    companion object {
        const val MAX_TITLE_LENGTH = 80
        const val MAX_NOTE_LENGTH = 280
    }
}
