package com.bastiensabos.betterhusband.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class IdeaTest {
    private val gift = Idea(text = "Pivoines", category = IdeaCategory.GIFT, createdAt = Instant.EPOCH)

    @Test
    fun `a new gift is still to buy`() {
        assertThat(gift.giftStage).isEqualTo(GiftStage.TO_BUY)
    }

    @Test
    fun `a bought gift waits to be given`() {
        assertThat(gift.copy(boughtAt = Instant.EPOCH).giftStage).isEqualTo(GiftStage.BOUGHT)
    }

    @Test
    fun `a given gift is given, bought or not`() {
        assertThat(gift.copy(done = true).giftStage).isEqualTo(GiftStage.GIVEN)
        assertThat(gift.copy(done = true, boughtAt = Instant.EPOCH).giftStage).isEqualTo(GiftStage.GIVEN)
    }

    @Test
    fun `outings and attentions have no gift stage`() {
        assertThat(gift.copy(category = IdeaCategory.OUTING).giftStage).isNull()
        assertThat(gift.copy(category = IdeaCategory.ATTENTION, boughtAt = Instant.EPOCH).giftStage).isNull()
    }
}
