package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.Letter
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class LetterMathTest {
    private val today = LocalDate.of(2027, 1, 20)

    private fun letter(
        id: Long,
        openOn: LocalDate,
        openedOn: LocalDate? = null,
    ) = Letter(id, "Texte $id", writtenOn = LocalDate.of(2026, 1, 20), openOn = openOn, openedOn = openedOn)

    @Test
    fun `a letter stays sealed until its day, then is ready until opened`() {
        val letter = letter(1, today.plusDays(1))

        assertThat(LetterMath.isSealed(letter, today)).isTrue()
        assertThat(LetterMath.isReady(letter, today)).isFalse()
        assertThat(LetterMath.isReady(letter, today.plusDays(1))).isTrue()
        assertThat(LetterMath.isReady(letter.copy(openedOn = today.plusDays(1)), today.plusDays(2))).isFalse()
        assertThat(LetterMath.isSealed(letter.copy(openedOn = today), today)).isFalse()
    }

    @Test
    fun `the opening date must be in the future, one year by default`() {
        assertThat(LetterMath.isValidOpenOn(today, today)).isFalse()
        assertThat(LetterMath.isValidOpenOn(today.plusDays(1), today)).isTrue()
        assertThat(LetterMath.defaultOpenOn(today)).isEqualTo(LocalDate.of(2028, 1, 20))
        assertThat(LetterMath.PRESET_MONTHS).containsExactly(1L, 6L, 12L).inOrder()
    }

    @Test
    fun `ready letters come first, then sealed ones, then the most recently opened`() {
        val sealedLater = letter(1, today.plusMonths(6))
        val sealedSoon = letter(2, today.plusDays(3))
        val ready = letter(3, today.minusDays(1))
        val openedLongAgo = letter(4, today.minusYears(1), openedOn = today.minusYears(1))
        val openedRecently = letter(5, today.minusDays(10), openedOn = today.minusDays(9))

        val sorted = LetterMath.sorted(listOf(sealedLater, openedLongAgo, sealedSoon, openedRecently, ready), today)

        assertThat(sorted.map { it.id }).containsExactly(3L, 2L, 1L, 5L, 4L).inOrder()
    }
}
