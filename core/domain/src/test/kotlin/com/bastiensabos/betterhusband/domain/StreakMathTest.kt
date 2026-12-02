package com.bastiensabos.betterhusband.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class StreakMathTest {
    private val today = LocalDate.of(2027, 1, 20)

    private fun days(vararg offsets: Long) = offsets.map { today.minusDays(it) }.toSet()

    @Test
    fun `no day done gives no streak`() {
        assertThat(StreakMath.current(emptySet(), today)).isEqualTo(0)
        assertThat(StreakMath.best(emptySet())).isEqualTo(0)
    }

    @Test
    fun `streak counts consecutive days ending today`() {
        assertThat(StreakMath.current(days(0, 1, 2), today)).isEqualTo(3)
    }

    @Test
    fun `streak is still alive when today is not done yet`() {
        assertThat(StreakMath.current(days(1, 2, 3, 4), today)).isEqualTo(4)
    }

    @Test
    fun `streak is over when neither today nor yesterday is done`() {
        assertThat(StreakMath.current(days(2, 3, 4), today)).isEqualTo(0)
    }

    @Test
    fun `a gap stops the count`() {
        assertThat(StreakMath.current(days(0, 1, 3, 4, 5), today)).isEqualTo(2)
    }

    @Test
    fun `best streak is the longest run ever`() {
        assertThat(StreakMath.best(days(0, 1, 5, 6, 7, 8, 12))).isEqualTo(4)
        assertThat(StreakMath.best(days(3))).isEqualTo(1)
    }

    @Test
    fun `week runs from monday to sunday and marks the days done`() {
        // 2027-01-20 est un mercredi : lundi 18 et mercredi 20 faits, mardi manqué, le reste à venir.
        val week = StreakMath.week(days(0, 2, 9), today)

        assertThat(week).containsExactly(true, false, true, false, false, false, false).inOrder()
    }

    @Test
    fun `week of a sunday still starts on the monday before`() {
        val sunday = LocalDate.of(2027, 1, 24)

        assertThat(StreakMath.week(setOf(sunday, LocalDate.of(2027, 1, 18)), sunday))
            .containsExactly(true, false, false, false, false, false, true)
            .inOrder()
    }

    @Test
    fun `paused days are stepped over, but a streak broken before the pause stays broken`() {
        val today = LocalDate.of(2027, 1, 20)
        val done = setOf(today.minusDays(5), today.minusDays(4), today.minusDays(1))
        val paused = setOf(today.minusDays(3), today.minusDays(2))

        assertThat(StreakMath.current(done, today, paused)).isEqualTo(3)
        // Un jour ni fait ni en pause avant la pause : la série d'avant ne revient pas.
        assertThat(StreakMath.current(setOf(today.minusDays(6)), today, paused + today.minusDays(1) + today)).isEqualTo(0)
    }
}
