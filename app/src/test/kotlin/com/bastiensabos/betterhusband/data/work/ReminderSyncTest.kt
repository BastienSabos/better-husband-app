package com.bastiensabos.betterhusband.data.work

import com.bastiensabos.betterhusband.data.repository.FakeImportantDateRepository
import com.bastiensabos.betterhusband.data.repository.FakeLetterRepository
import com.bastiensabos.betterhusband.data.repository.FakePaperRepository
import com.bastiensabos.betterhusband.data.repository.FakePartnerRepository
import com.bastiensabos.betterhusband.domain.ObserveUpcomingDatesUseCase
import com.bastiensabos.betterhusband.domain.PlannedReminder
import com.bastiensabos.betterhusband.domain.ReminderPlanner
import com.bastiensabos.betterhusband.domain.model.DateKind
import com.bastiensabos.betterhusband.domain.model.ImportantDate
import com.bastiensabos.betterhusband.domain.model.Paper
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ReminderSyncTest {
    private val clock = Clock.fixed(Instant.parse("2027-03-10T09:00:00Z"), ZoneOffset.UTC)
    private val dates = FakeImportantDateRepository()
    private val papers = FakePaperRepository()
    private val letters = FakeLetterRepository()
    private val scheduler = RecordingScheduler()

    // La synchro tourne dans backgroundScope : advanceUntilIdle() s'arrête dès qu'il ne reste que du travail de fond,
    // runCurrent() l'exécute.
    private fun sync(scope: kotlinx.coroutines.CoroutineScope) =
        ReminderSync(
            ObserveUpcomingDatesUseCase(FakePartnerRepository(), dates, clock),
            papers,
            letters,
            ReminderPlanner(clock),
            scheduler,
            scope,
        )

    @Test
    fun `syncOnce plans reminders for current dates`() =
        runTest {
            dates.save(ImportantDate(title = "Mariage", kind = DateKind.ANNIVERSARY, date = LocalDate.of(2015, 4, 12), recurring = true))

            sync(this).syncOnce()

            assertThat(scheduler.calls.single().map { it.offsetDays }).containsExactly(14, 3, 0).inOrder()
        }

    @Test
    fun `start ensures the daily sync and reschedules when dates change`() =
        runTest {
            sync(backgroundScope).start()
            runCurrent()
            assertThat(scheduler.dailySyncEnsured).isTrue()
            assertThat(scheduler.calls.last()).isEmpty()

            dates.save(ImportantDate(title = "Mariage", kind = DateKind.ANNIVERSARY, date = LocalDate.of(2015, 4, 12), recurring = true))
            runCurrent()

            assertThat(scheduler.calls.last()).hasSize(3)
        }

    @Test
    fun `an unchanged plan is not rescheduled again`() =
        runTest {
            sync(backgroundScope).start()
            runCurrent()
            val before = scheduler.calls.size

            // Modifier un titre ne change aucun rappel : pas de nouvelle planification.
            val id = dates.save(ImportantDate(title = "A", kind = DateKind.OTHER, date = LocalDate.of(2027, 9, 1), recurring = false))
            runCurrent()
            dates.save(ImportantDate(id, "B", DateKind.OTHER, LocalDate.of(2027, 9, 1), recurring = false))
            runCurrent()

            assertThat(scheduler.calls.size).isEqualTo(before)
        }

    @Test
    fun `a sealed letter is reminded on its opening day`() =
        runTest {
            sync(backgroundScope).start()
            runCurrent()

            letters.add("Pour plus tard", LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 20))
            runCurrent()

            assertThat(scheduler.calls.last().map { it.workName }).containsExactly("reminder-letter-1-j0")
        }

    @Test
    fun `papers are planned along with dates and follow their changes`() =
        runTest {
            sync(backgroundScope).start()
            runCurrent()

            papers.save(Paper(title = "Contrôle technique", dueOn = LocalDate.of(2027, 3, 20)))
            runCurrent()

            assertThat(scheduler.calls.last().map { it.workName }).containsExactly("reminder-paper-1-j7", "reminder-paper-1-j0").inOrder()
        }

    private class RecordingScheduler : ReminderScheduler {
        val calls = mutableListOf<List<PlannedReminder>>()
        var dailySyncEnsured = false

        override fun reschedule(reminders: List<PlannedReminder>) {
            calls += reminders
        }

        override fun ensureDailySync() {
            dailySyncEnsured = true
        }

        override fun clearShown() = Unit
    }
}
