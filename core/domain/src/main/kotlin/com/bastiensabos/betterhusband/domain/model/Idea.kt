package com.bastiensabos.betterhusband.domain.model

import java.time.Instant

enum class IdeaCategory {
    GIFT,
    OUTING,
    ATTENTION,
}

/** Où en est un cadeau : on le note, on l'achète (et on le cache), on l'offre. */
enum class GiftStage {
    TO_BUY,
    BOUGHT,
    GIVEN,
}

/** Une idée notée au fil de l'eau (« a dit aimer… »). [done] : offerte, faite ou écartée, pour ne pas se répéter. */
data class Idea(
    val id: Long = 0,
    val text: String,
    val category: IdeaCategory,
    val createdAt: Instant,
    val done: Boolean = false,
    /** L'envie de l'autre dont cette idée s'occupe (« Je m'en occupe »), ou `null`. Jamais partagée. */
    val wishUid: String? = null,
    /** Cadeau acheté à cet instant, `null` s'il reste à acheter. */
    val boughtAt: Instant? = null,
    /** Où le cadeau attend d'être offert (« armoire du haut »), `null` si rien n'est noté. */
    val hidingPlace: String? = null,
) {
    /** `null` hors cadeaux. Un cadeau offert l'est même s'il n'a jamais été marqué acheté (acheté et offert le même jour). */
    val giftStage: GiftStage?
        get() =
            when {
                category != IdeaCategory.GIFT -> null
                done -> GiftStage.GIVEN
                boughtAt != null -> GiftStage.BOUGHT
                else -> GiftStage.TO_BUY
            }
}
