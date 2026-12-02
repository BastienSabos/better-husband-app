package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.DateKind
import com.bastiensabos.betterhusband.domain.model.DateLabel
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.domain.model.UpcomingDate
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ReminderPlannerTest {
    private val clock = Clock.fixed(Instant.parse("2027-03-10T09:00:00Z"), ZoneOffset.UTC)
    private val planner = ReminderPlanner(clock)

    private fun upcoming(
        key: String,
        date: LocalDate,
    ) = UpcomingDate(key, DateLabel.Custom("x"), DateKind.OTHER, date, daysUntil = 0, yearsSince = null, editableId = null)

    @Test
    fun `plans J-14, J-3 and day-of at 9am for a date far enough away`() {
        val plan = planner.plan(listOf(upcoming("a", LocalDate.of(2027, 4, 12))))

        assertThat(plan.map { it.workName })
            .containsExactly("reminder-a-j14", "reminder-a-j3", "reminder-a-j0")
            .inOrder()
        assertThat(plan.map { it.triggerAt.toLocalDate() })
            .containsExactly(LocalDate.of(2027, 3, 29), LocalDate.of(2027, 4, 9), LocalDate.of(2027, 4, 12))
            .inOrder()
        assertThat(plan.map { it.triggerAt.hour }.distinct()).containsExactly(9)
    }

    @Test
    fun `skips reminders already in the past`() {
        val plan = planner.plan(listOf(upcoming("a", LocalDate.of(2027, 3, 11))))

        assertThat(plan.map { it.offsetDays }).containsExactly(0)
    }

    @Test
    fun `a reminder due exactly now is skipped`() {
        assertThat(planner.plan(listOf(upcoming("a", LocalDate.of(2027, 3, 10))))).isEmpty()
    }

    @Test
    fun `dates beyond the horizon are not planned yet`() {
        assertThat(planner.plan(listOf(upcoming("a", LocalDate.of(2027, 9, 1))))).isEmpty()
    }

    @Test
    fun `local time stays 9am across the spring daylight saving change`() {
        val paris = ZoneId.of("Europe/Paris")
        val parisPlanner = ReminderPlanner(Clock.fixed(Instant.parse("2027-03-20T09:00:00Z"), paris))

        val plan = parisPlanner.plan(listOf(upcoming("a", LocalDate.of(2027, 3, 28))))

        assertThat(plan.map { it.triggerAt.hour }.distinct()).containsExactly(9)
        assertThat(plan.single { it.offsetDays == 0 }.triggerAt.toInstant()).isEqualTo(Instant.parse("2027-03-28T07:00:00Z"))
    }

    @Test
    fun `results are sorted by trigger time across dates`() {
        val plan = planner.plan(listOf(upcoming("late", LocalDate.of(2027, 4, 12)), upcoming("soon", LocalDate.of(2027, 3, 20))))

        assertThat(plan.map { it.triggerAt }).isInOrder()
    }

    @Test
    fun `selectDue matches only the right key and offset`() {
        val item = upcoming("a", LocalDate.of(2027, 3, 13)).copy(daysUntil = 3)

        assertThat(ReminderPlanner.selectDue(listOf(item), "a", 3)).isEqualTo(item)
        assertThat(ReminderPlanner.selectDue(listOf(item), "a", 14)).isNull()
        assertThat(ReminderPlanner.selectDue(listOf(item), "b", 3)).isNull()
    }

    @Test
    fun `papers are reminded a month, a week and the day before, within the horizon`() {
        val plan = planner.planPapers(listOf(Paper(7, "Assurance auto", LocalDate.of(2027, 4, 12))))

        assertThat(plan.map { it.workName }).containsExactly("reminder-paper-7-j30", "reminder-paper-7-j7", "reminder-paper-7-j0").inOrder()
        assertThat(plan.first().triggerAt.toLocalDate()).isEqualTo(LocalDate.of(2027, 3, 13))
    }

    @Test
    fun `a paper reminder fires only if the paper still falls due that day`() {
        val paper = Paper(7, "Assurance auto", LocalDate.of(2027, 3, 17))
        val today = LocalDate.of(2027, 3, 10)

        assertThat(ReminderPlanner.selectDuePaper(listOf(paper), "paper-7", 7, today)).isEqualTo(paper)
        assertThat(ReminderPlanner.selectDuePaper(listOf(paper.copy(dueOn = paper.dueOn.plusYears(1))), "paper-7", 7, today)).isNull()
        assertThat(ReminderPlanner.selectDuePaper(emptyList(), "paper-7", 7, today)).isNull()
    }

    @Test
    fun `a letter is reminded once, on its opening day, unless already opened`() {
        val letter = Letter(4, "Pour plus tard", LocalDate.of(2027, 1, 1), openOn = LocalDate.of(2027, 3, 20))

        val plan = planner.planLetters(listOf(letter, letter.copy(id = 5, openedOn = LocalDate.of(2027, 3, 1))))

        assertThat(plan.map { it.workName }).containsExactly("reminder-letter-4-j0")
        assertThat(plan.single().triggerAt.toLocalDate()).isEqualTo(LocalDate.of(2027, 3, 20))
        assertThat(ReminderPlanner.selectDueLetter(listOf(letter), "letter-4", LocalDate.of(2027, 3, 20))).isEqualTo(letter)
        assertThat(ReminderPlanner.selectDueLetter(listOf(letter), "letter-4", LocalDate.of(2027, 3, 19))).isNull()
        // Travail lancé en retard (téléphone éteint le jour J) : le rappel part quand même, dans une limite.
        assertThat(ReminderPlanner.selectDueLetter(listOf(letter), "letter-4", LocalDate.of(2027, 3, 22))).isEqualTo(letter)
        assertThat(ReminderPlanner.selectDueLetter(listOf(letter), "letter-4", LocalDate.of(2027, 3, 23))).isNull()
        assertThat(
            ReminderPlanner.selectDueLetter(
                listOf(letter.copy(openedOn = LocalDate.of(2027, 3, 20))),
                "letter-4",
                LocalDate.of(2027, 3, 20),
            ),
        ).isNull()
        assertThat(ReminderPlanner.selectDueLetter(emptyList(), "letter-4", LocalDate.of(2027, 3, 20))).isNull()
    }

    @Test
    fun `a letter a year away is planned only once the horizon reaches it, and not after nine on its day`() {
        val letter = Letter(4, "Pour plus tard", LocalDate.of(2027, 3, 10), openOn = LocalDate.of(2028, 3, 10))
        assertThat(planner.planLetters(listOf(letter))).isEmpty()

        val later = ReminderPlanner(Clock.fixed(Instant.parse("2028-02-20T09:00:00Z"), ZoneOffset.UTC))
        assertThat(later.planLetters(listOf(letter)).map { it.workName }).containsExactly("reminder-letter-4-j0")

        val sameDayAfterNine = ReminderPlanner(Clock.fixed(Instant.parse("2028-03-10T10:00:00Z"), ZoneOffset.UTC))
        assertThat(sameDayAfterNine.planLetters(listOf(letter))).isEmpty()
    }

    @Test
    fun `a paper beyond the horizon or already past plans nothing yet`() {
        val far = Paper(1, "Passeport", LocalDate.of(2027, 6, 30))
        val past = Paper(2, "Contrôle technique", LocalDate.of(2027, 3, 1))

        assertThat(planner.planPapers(listOf(far, past))).isEmpty()
    }

    @Test
    fun `the month-ahead reminder appears once the horizon reaches it`() {
        val paper = Paper(1, "Assurance auto", LocalDate.of(2027, 6, 10))
        assertThat(planner.planPapers(listOf(paper))).isEmpty()

        val later = ReminderPlanner(Clock.fixed(Instant.parse("2027-05-01T09:00:00Z"), ZoneOffset.UTC))

        assertThat(later.planPapers(listOf(paper)).map { it.offsetDays }).containsExactly(30, 7, 0).inOrder()
    }
}
