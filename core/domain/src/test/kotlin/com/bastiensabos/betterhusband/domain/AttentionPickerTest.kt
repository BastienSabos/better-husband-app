package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.AttentionReaction
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class AttentionPickerTest {
    private val day = LocalDate.of(2027, 1, 20)
    private val bank = (0 until 150).toList()

    @Test
    fun `same day and history give the same attention`() {
        assertThat(AttentionPicker.pick(day, bank, listOf(3, 4))).isEqualTo(AttentionPicker.pick(day, bank, listOf(3, 4)))
    }

    @Test
    fun `picked id is inside the bank`() {
        repeat(400) { offset ->
            val id = AttentionPicker.pick(day.plusDays(offset.toLong()), bank, emptyList())
            assertThat(id).isIn(0 until 150)
        }
    }

    @Test
    fun `recent attentions are not picked again`() {
        val first = AttentionPicker.pick(day, bank, emptyList())

        val next = AttentionPicker.pick(day, bank, listOf(first))

        assertThat(next).isNotEqualTo(first)
    }

    @Test
    fun `skipped attentions are not picked either`() {
        val first = AttentionPicker.pick(day, bank, emptyList())
        val second = AttentionPicker.pick(day, bank, emptyList(), skip = listOf(first))
        val third = AttentionPicker.pick(day, bank, emptyList(), skip = listOf(first, second))

        assertThat(setOf(first, second, third)).hasSize(3)
    }

    @Test
    fun `consecutive days do not propose neighbouring attentions`() {
        val a = AttentionPicker.pick(day, bank, emptyList())
        val b = AttentionPicker.pick(day.plusDays(1), bank, emptyList())

        assertThat(Math.abs(a - b)).isGreaterThan(1)
    }

    @Test
    fun `when everything is excluded a repeat is accepted`() {
        val id = AttentionPicker.pick(day, listOf(0, 1, 2), recentIds = listOf(0, 1, 2))

        assertThat(id).isIn(0 until 3)
    }

    @Test
    fun `an empty bank is refused`() {
        assertThrows(IllegalArgumentException::class.java) { AttentionPicker.pick(day, emptyList(), emptyList()) }
    }

    @Test
    fun `only eligible ids are picked`() {
        val eligible = listOf(5, 10_003, 200_001)

        repeat(50) { offset ->
            assertThat(AttentionPicker.pick(day.plusDays(offset.toLong()), eligible, emptyList())).isIn(eligible)
        }
    }

    @Test
    fun `a lukewarm attention stays away six months, others come back after a month`() {
        val log =
            listOf(
                AttentionLogEntry(day.minusDays(40), attentionId = 1, done = true, reaction = AttentionReaction.TOUCHED),
                AttentionLogEntry(day.minusDays(40), attentionId = 2, done = true, reaction = AttentionReaction.MEH),
                AttentionLogEntry(day.minusDays(170), attentionId = 3, done = true, reaction = AttentionReaction.UNNOTICED),
                AttentionLogEntry(day.minusDays(200), attentionId = 4, done = true, reaction = AttentionReaction.UNNOTICED),
                AttentionLogEntry(day.minusDays(5), attentionId = 5),
                AttentionLogEntry(day, attentionId = 6),
            )

        assertThat(AttentionPicker.recentIds(log, day)).containsExactly(5)
        assertThat(AttentionPicker.lukewarmIds(log, day)).containsExactly(2)
    }

    @Test
    fun `a lukewarm attention comes back only when nothing else is left`() {
        val small = listOf(10, 11)
        val first = AttentionPicker.pick(day, small, emptyList())
        val other = small.single { it != first }

        assertThat(AttentionPicker.pick(day, small, emptyList(), avoid = listOf(first))).isEqualTo(other)
        assertThat(AttentionPicker.pick(day, small, listOf(other), avoid = listOf(first))).isEqualTo(first)
    }
}
