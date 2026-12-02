package com.bastiensabos.betterhusband.domain.model

import java.time.LocalDate

/**
 * Une lettre écrite aujourd'hui pour plus tard : elle reste scellée jusqu'à [openOn]. L'appli ne l'envoie jamais ; c'est
 * l'utilisateur qui la lit, la recopie ou la donne.
 */
data class Letter(
    val id: Long = 0,
    val body: String,
    val writtenOn: LocalDate,
    val openOn: LocalDate,
    /** Le jour où elle a été ouverte, `null` tant qu'elle ne l'est pas. */
    val openedOn: LocalDate? = null,
) {
    companion object {
        const val MAX_BODY_LENGTH = 5_000
    }
}
