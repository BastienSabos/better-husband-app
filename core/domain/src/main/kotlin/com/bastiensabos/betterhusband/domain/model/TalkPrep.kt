package com.bastiensabos.betterhusband.domain.model

import java.time.Instant

/**
 * Une discussion délicate préparée à l'avance : le sujet, ce que je ressens, ce dont j'ai besoin, une demande concrète
 * et le bon moment pour en parler. Privée, jamais partagée, même en duo.
 */
data class TalkPrep(
    val id: Long = 0,
    val topic: String,
    val feeling: String = "",
    val need: String = "",
    val request: String = "",
    val moment: String = "",
    val createdAt: Instant,
    /** La discussion a eu lieu : la fiche reste, en bas de la liste, pour s'en souvenir. */
    val done: Boolean = false,
)
