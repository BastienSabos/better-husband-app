package com.bastiensabos.betterhusband.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class CareMathTest {
    private val today = LocalDate.of(2027, 1, 20)
    private val bank = (1..10).map { "Geste $it" }

    @Test
    fun `care mode lasts two weeks at most and not before it starts`() {
        assertThat(CareMath.isActive(null, today)).isFalse()
        assertThat(CareMath.isActive(today, today)).isTrue()
        assertThat(CareMath.isActive(today.minusDays(13), today)).isTrue()
        assertThat(CareMath.isActive(today.minusDays(14), today)).isFalse()
        assertThat(CareMath.isActive(today.plusDays(1), today)).isFalse()
    }

    @Test
    fun `gestures are stable for a day and change page by page`() {
        val first = CareMath.gestures(bank, today, page = 0, count = 3)

        assertThat(first).hasSize(3)
        assertThat(CareMath.gestures(bank, today, 0, 3)).isEqualTo(first)
        assertThat(CareMath.gestures(bank, today, 1, 3)).containsNoneIn(first)
        assertThat(CareMath.gestures(emptyList(), today, 0, 3)).isEmpty()
        assertThat(CareMath.gestures(bank.take(2), today, 0, 3)).hasSize(2)
    }
}
