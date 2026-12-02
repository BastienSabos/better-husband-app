package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.data.repository.DuoSession
import com.bastiensabos.betterhusband.data.repository.FakeAttentionLogRepository
import com.bastiensabos.betterhusband.data.repository.FakeCareRepository
import com.bastiensabos.betterhusband.data.repository.FakeCoupleProfileRepository
import com.bastiensabos.betterhusband.data.repository.FakeDuoRepository
import com.bastiensabos.betterhusband.data.repository.FakeHouseholdTaskRepository
import com.bastiensabos.betterhusband.data.repository.FakeIdeaRepository
import com.bastiensabos.betterhusband.data.repository.FakeImportantDateRepository
import com.bastiensabos.betterhusband.data.repository.FakeLetterRepository
import com.bastiensabos.betterhusband.data.repository.FakePaperRepository
import com.bastiensabos.betterhusband.data.repository.FakePartnerRepository
import com.bastiensabos.betterhusband.data.repository.FakePauseRepository
import com.bastiensabos.betterhusband.data.repository.FakeRitualRepository
import com.bastiensabos.betterhusband.data.repository.FakeTalkPrepRepository
import com.bastiensabos.betterhusband.data.repository.FakeTogetherRepository
import com.bastiensabos.betterhusband.data.work.FakeReminderScheduler
import com.bastiensabos.betterhusband.domain.model.AddressForm
import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.CoupleProfile
import com.bastiensabos.betterhusband.domain.model.DateKind
import com.bastiensabos.betterhusband.domain.model.HouseholdTask
import com.bastiensabos.betterhusband.domain.model.Idea
import com.bastiensabos.betterhusband.domain.model.IdeaCategory
import com.bastiensabos.betterhusband.domain.model.ImportantDate
import com.bastiensabos.betterhusband.domain.model.KidsAtHome
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.domain.model.Partner
import com.bastiensabos.betterhusband.domain.model.PausePeriod
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import com.bastiensabos.betterhusband.domain.model.TaskRepeat
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class UserDataUseCasesTest {
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2027, 1, 20)
    private val partners = FakePartnerRepository(Partner("Camille", AddressForm.NEUTRAL))
    private val dates =
        FakeImportantDateRepository(listOf(ImportantDate(1, "Voyage", DateKind.OTHER, today.plusDays(30), recurring = false)))
    private val ideas = FakeIdeaRepository(listOf(Idea(1, "Un livre", IdeaCategory.GIFT, Instant.parse("2027-01-10T08:00:00Z"))))
    private val tasks = FakeHouseholdTaskRepository(listOf(HouseholdTask(1, "Courses", TaskRepeat.WEEKLY, today)))
    private val attentions = FakeAttentionLogRepository(listOf(AttentionLogEntry(today, attentionId = 3)))
    private val coupleProfile = FakeCoupleProfileRepository(CoupleProfile(kids = KidsAtHome.NONE))
    private val talks = FakeTalkPrepRepository(listOf(TalkPrep(1, "Les vacances", createdAt = Instant.parse("2027-01-12T20:00:00Z"))))
    private val rituals = FakeRitualRepository(listOf(Ritual(1, "Un café ensemble", RitualRhythm.DAILY, LocalDate.of(2027, 1, 4))))
    private val papers = FakePaperRepository(listOf(Paper(1, "Contrôle technique", LocalDate.of(2027, 3, 1))))
    private val together = FakeTogetherRepository(listOf(TogetherItem(1, "Voir la mer en hiver", LocalDate.of(2027, 1, 4))))
    private val care = FakeCareRepository(LocalDate.of(2027, 1, 18))
    private val pauses = FakePauseRepository(listOf(PausePeriod(1, LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 19))))
    private val letters = FakeLetterRepository(listOf(Letter(1, "Pour nos dix ans", today, LocalDate.of(2028, 1, 20))))
    private val scheduler = FakeReminderScheduler()
    private val duo = FakeDuoRepository(DuoSession("duo-1", "me", ended = false))

    @Test
    fun `export gathers every repository and stamps the current time`() =
        runTest {
            val json =
                ExportUserDataUseCase(
                    partners,
                    dates,
                    ideas,
                    tasks,
                    attentions,
                    coupleProfile,
                    talks,
                    rituals,
                    together,
                    papers,
                    care,
                    letters,
                    pauses,
                    clock,
                )()

            assertThat(json).contains("\"exportedAt\": \"2027-01-20T09:00:00Z\"")
            assertThat(json).contains("\"firstName\": \"Camille\"")
            assertThat(json).contains("\"title\": \"Voyage\"")
            assertThat(json).contains("\"text\": \"Un livre\"")
            assertThat(json).contains("\"title\": \"Courses\"")
            assertThat(json).contains("\"attentionId\": 3")
            assertThat(json).contains("\"kids\": \"NONE\"")
            assertThat(json).contains("\"topic\": \"Les vacances\"")
            assertThat(json).contains("\"rhythm\": \"DAILY\"")
            assertThat(json).contains("\"text\": \"Voir la mer en hiver\"")
            assertThat(json).contains("\"dueOn\": \"2027-03-01\"")
            assertThat(json).contains("\"careModeSince\": \"2027-01-18\"")
            assertThat(json).contains("\"body\": \"Pour nos dix ans\"")
            assertThat(json).contains("\"until\": \"2027-01-19\"")
        }

    @Test
    fun `a care mode that ended on its own is not exported`() =
        runTest {
            care.start(today.minusDays(CareMath.MAX_DAYS))

            val json =
                ExportUserDataUseCase(
                    partners,
                    dates,
                    ideas,
                    tasks,
                    attentions,
                    coupleProfile,
                    talks,
                    rituals,
                    together,
                    papers,
                    care,
                    letters,
                    pauses,
                    clock,
                )()

            assertThat(json).contains("\"careModeSince\": null")
        }

    @Test
    fun `delete all empties every repository and cancels the reminders`() =
        runTest {
            DeleteAllUserDataUseCase(
                partners,
                dates,
                ideas,
                tasks,
                attentions,
                coupleProfile,
                scheduler,
                duo,
                talks,
                rituals,
                together,
                papers,
                care,
                letters,
                pauses,
            )()

            assertThat(partners.state.value).isNull()
            assertThat(dates.state.value).isEmpty()
            assertThat(ideas.state.value).isEmpty()
            assertThat(tasks.state.value).isEmpty()
            assertThat(attentions.state.value).isEmpty()
            assertThat(coupleProfile.state.value).isEqualTo(CoupleProfile())
            assertThat(duo.state.value).isNull()
            assertThat(talks.state.value).isEmpty()
            assertThat(rituals.state.value).isEmpty()
            assertThat(together.state.value).isEmpty()
            assertThat(papers.state.value).isEmpty()
            assertThat(care.state.value).isNull()
            assertThat(letters.state.value).isEmpty()
            assertThat(pauses.state.value).isEmpty()
            assertThat(scheduler.calls).containsExactly(emptyList<PlannedReminder>())
            assertThat(scheduler.cleared).isTrue()
        }
}
