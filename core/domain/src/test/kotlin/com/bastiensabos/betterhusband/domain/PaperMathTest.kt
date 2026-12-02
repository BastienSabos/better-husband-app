package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.Paper
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class PaperMathTest {
    private val today = LocalDate.of(2027, 1, 20)

    @Test
    fun `days until is negative once the deadline has passed`() {
        assertThat(PaperMath.daysUntil(Paper(title = "Passeport", dueOn = today.plusDays(12)), today)).isEqualTo(12)
        assertThat(PaperMath.daysUntil(Paper(title = "Passeport", dueOn = today.minusDays(3)), today)).isEqualTo(-3)
    }

    @Test
    fun `papers are sorted by deadline, late ones first`() {
        val late = Paper(1, "Contrôle technique", today.minusDays(3))
        val soon = Paper(2, "Mutuelle", today.plusDays(5))
        val later = Paper(3, "Passeport", today.plusMonths(6))

        assertThat(PaperMath.sorted(listOf(later, soon, late))).containsExactly(late, soon, later).inOrder()
    }

    @Test
    fun `a yearly paper comes back next year, a one-off one is gone`() {
        val yearly = Paper(1, "Assurance habitation", LocalDate.of(2027, 2, 28), yearly = true)

        assertThat(PaperMath.afterHandled(yearly, today)?.dueOn).isEqualTo(LocalDate.of(2028, 2, 28))
        assertThat(PaperMath.afterHandled(yearly.copy(yearly = false), today)).isNull()
    }

    @Test
    fun `a yearly paper years late comes back at its next date to come`() {
        val forgotten = Paper(1, "Ramonage", LocalDate.of(2025, 1, 10), yearly = true)

        assertThat(PaperMath.afterHandled(forgotten, today)?.dueOn).isEqualTo(LocalDate.of(2027, 1, 10).plusYears(1))
    }

    @Test
    fun `a yearly paper on 29 February moves to 28 February the next year`() {
        val leap = Paper(1, "Assurance", LocalDate.of(2028, 2, 29), yearly = true)

        assertThat(PaperMath.afterHandled(leap, LocalDate.of(2028, 3, 1))?.dueOn).isEqualTo(LocalDate.of(2029, 2, 28))
    }
}
