package com.bastiensabos.betterhusband.domain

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
    fun `paused days neither count in the streak nor break it`() {
        val done = setOf(today.minusDays(5), today.minusDays(4), today.minusDays(1))
        val paused = setOf(today.minusDays(3), today.minusDays(2))

        assertThat(StreakMath.current(done, today)).isEqualTo(1)
        assertThat(StreakMath.current(done, today, paused)).isEqualTo(3)
        // En pause aujourd'hui : la série d'avant reste affichée telle quelle.
        assertThat(StreakMath.current(done - today.minusDays(1), today, paused + today.minusDays(1) + today)).isEqualTo(2)
    }
}
