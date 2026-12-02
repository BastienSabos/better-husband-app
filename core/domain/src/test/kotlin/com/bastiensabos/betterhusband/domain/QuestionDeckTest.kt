package com.bastiensabos.betterhusband.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QuestionDeckTest {
    @Test
    fun `every question comes once before any comes back`() {
        val seen = (0 until 30).map { QuestionDeck.indexAt(size = 30, seed = 7, position = it) }

        assertThat(seen).containsExactlyElementsIn(0 until 30)
    }

    @Test
    fun `the same seed gives the same order`() {
        assertThat(QuestionDeck.order(20, seed = 42)).isEqualTo(QuestionDeck.order(20, seed = 42))
    }

    @Test
    fun `the deck starts over once finished`() {
        assertThat(QuestionDeck.indexAt(10, seed = 3, position = 10)).isEqualTo(QuestionDeck.indexAt(10, seed = 3, position = 0))
    }

    @Test
    fun `an empty theme has no question`() {
        assertThat(QuestionDeck.indexAt(0, seed = 1, position = 0)).isNull()
    }
}
