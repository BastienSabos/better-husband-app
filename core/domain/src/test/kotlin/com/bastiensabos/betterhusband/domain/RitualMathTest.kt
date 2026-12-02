package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class RitualMathTest {
    // Un mercredi.
    private val today = LocalDate.of(2027, 1, 20)

    private fun ritual(
        rhythm: RitualRhythm,
        lastDoneOn: LocalDate?,
        id: Long = 1,
    ) = Ritual(id, "Rituel $id", rhythm, LocalDate.of(2027, 1, 1), lastDoneOn)

    @Test
    fun `a daily ritual is done only on the day it was checked`() {
        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.DAILY, today), today)).isTrue()
        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.DAILY, today.minusDays(1)), today)).isFalse()
        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.DAILY, null), today)).isFalse()
    }

    @Test
    fun `a weekly ritual stays done from monday to sunday`() {
        val monday = LocalDate.of(2027, 1, 18)

        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.WEEKLY, monday), today)).isTrue()
        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.WEEKLY, monday), LocalDate.of(2027, 1, 24))).isTrue()
        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.WEEKLY, monday.minusDays(1)), today)).isFalse()
    }

    @Test
    fun `a date in the future, after a clock change, does not count as done`() {
        assertThat(RitualMath.isDoneFor(ritual(RitualRhythm.WEEKLY, today.plusDays(2)), today)).isFalse()
    }

    @Test
    fun `daily rituals come first, each group in the order they were added`() {
        val list = listOf(ritual(RitualRhythm.WEEKLY, null, 1), ritual(RitualRhythm.DAILY, null, 3), ritual(RitualRhythm.DAILY, null, 2))

        assertThat(RitualMath.sorted(list).map { it.id }).containsExactly(2L, 3L, 1L).inOrder()
    }
}
