package com.bastiensabos.betterhusband.domain.model

import java.time.LocalDate

/**
 * Une chose à faire ensemble (voyage, expérience, défi). Cochée le jour où on l'a faite, avec un mot pour s'en
 * souvenir ; elle reste alors dans « Déjà fait », année après année.
 */
data class TogetherItem(
    val id: Long = 0,
    val text: String,
    val createdOn: LocalDate,
    /** Faite ce jour-là, `null` si elle reste à faire. */
    val doneOn: LocalDate? = null,
    /** Un mot pour s'en souvenir, vide si rien n'est noté. */
    val memory: String = "",
) {
    companion object {
        const val MAX_TEXT_LENGTH = 120
        const val MAX_MEMORY_LENGTH = 280
    }
}
