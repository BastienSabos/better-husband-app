package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.PausePeriod
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class PauseMathTest {
    private val today = LocalDate.of(2027, 1, 20)

    @Test
    fun `a pause covers its days, today included, and ends on its own`() {
        val pause = PauseMath.start(today, 7)

        assertThat(pause.until).isEqualTo(LocalDate.of(2027, 1, 26))
        assertThat(PauseMath.active(listOf(pause), today)).isEqualTo(pause)
        assertThat(PauseMath.active(listOf(pause), pause.until)).isEqualTo(pause)
        assertThat(PauseMath.active(listOf(pause), pause.until.plusDays(1))).isNull()
        assertThat(PauseMath.PRESET_DAYS).containsExactly(7L, 14L, 30L).inOrder()
    }

    @Test
    fun `resuming ends the pause yesterday, or removes it when it began today`() {
        val pause = PausePeriod(1, today.minusDays(3), today.plusDays(4))

        assertThat(PauseMath.resumed(pause, today)).isEqualTo(pause.copy(until = today.minusDays(1)))
        assertThat(PauseMath.resumed(PauseMath.start(today, 7), today)).isNull()
    }

    @Test
    fun `paused days stop at today`() {
        val pause = PausePeriod(1, today.minusDays(1), today.plusDays(5))

        assertThat(PauseMath.pausedDays(listOf(pause), today)).containsExactly(today.minusDays(1), today)
    }

    @Test
    fun `a pause before the day the streak broke is no longer needed`() {
        val old = PausePeriod(1, today.minusDays(20), today.minusDays(15))
        val bridging = PausePeriod(2, today.minusDays(3), today.minusDays(2))
        val done = setOf(today.minusDays(5), today.minusDays(4), today.minusDays(1))

        assertThat(PauseMath.obsolete(listOf(old, bridging), done, today)).containsExactly(old)
    }

    @Test
    fun `attentions drawn but never done during a pause do not count as seen`() {
        val pause = PausePeriod(1, today.minusDays(3), today.minusDays(1))
        val unseen = AttentionLogEntry(today.minusDays(2), attentionId = 4)
        val doneAnyway = AttentionLogEntry(today.minusDays(1), attentionId = 5, done = true)
        val before = AttentionLogEntry(today.minusDays(5), attentionId = 6)

        assertThat(PauseMath.withoutUnseen(listOf(before, unseen, doneAnyway), listOf(pause), today))
            .containsExactly(before, doneAnyway)
    }
}
