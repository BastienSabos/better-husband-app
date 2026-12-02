package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.data.repository.AttentionLogRepository
import com.bastiensabos.betterhusband.data.repository.CareRepository
import com.bastiensabos.betterhusband.data.repository.CoupleProfileRepository
import com.bastiensabos.betterhusband.data.repository.DuoRepository
import com.bastiensabos.betterhusband.data.repository.HouseholdTaskRepository
import com.bastiensabos.betterhusband.data.repository.IdeaRepository
import com.bastiensabos.betterhusband.data.repository.ImportantDateRepository
import com.bastiensabos.betterhusband.data.repository.LetterRepository
import com.bastiensabos.betterhusband.data.repository.PaperRepository
import com.bastiensabos.betterhusband.data.repository.PartnerRepository
import com.bastiensabos.betterhusband.data.repository.PauseRepository
import com.bastiensabos.betterhusband.data.repository.RitualRepository
import com.bastiensabos.betterhusband.data.repository.TalkPrepRepository
import com.bastiensabos.betterhusband.data.repository.TogetherRepository
import com.bastiensabos.betterhusband.data.work.ReminderScheduler
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** Droit d'accès et de portabilité : tout ce que l'app a enregistré, en un JSON lisible. */
class ExportUserDataUseCase
    @Inject
    constructor(
        private val partners: PartnerRepository,
        private val dates: ImportantDateRepository,
        private val ideas: IdeaRepository,
        private val tasks: HouseholdTaskRepository,
        private val attentions: AttentionLogRepository,
        private val coupleProfile: CoupleProfileRepository,
        private val talks: TalkPrepRepository,
        private val rituals: RitualRepository,
        private val together: TogetherRepository,
        private val papers: PaperRepository,
        private val care: CareRepository,
        private val letters: LetterRepository,
        private val pauses: PauseRepository,
        private val clock: Clock,
    ) {
        suspend operator fun invoke(): String {
            val log = attentions.observeAll().first()
            val periods = pauses.observeAll().first()
            val today = LocalDate.now(clock)
            return DataExport.toJson(
                UserDataSnapshot(
                    partner = partners.observePartner().first(),
                    dates = dates.observeAll().first(),
                    ideas = ideas.observeAll().first(),
                    tasks = tasks.observeAll().first(),
                    attentions = log,
                    exportedAt = Instant.now(clock),
                    coupleProfile = coupleProfile.observe().first(),
                    talks = talks.observeAll().first(),
                    rituals = rituals.observeAll().first(),
                    together = together.observeAll().first(),
                    papers = papers.observeAll().first(),
                    // Un mode terminé de lui-même ne sort pas : sa date ne sert plus à rien.
                    careModeSince = care.observeSince().first()?.takeIf { CareMath.isActive(it, LocalDate.now(clock)) },
                    letters = letters.observeAll().first(),
                    // Seules les pauses qui servent encore à la série : les autres sont effacées au prochain jour.
                    pauses = periods - PauseMath.obsolete(periods, log.filter { it.done }.map { it.date }.toSet(), today).toSet(),
                ),
            )
        }
    }

/**
 * Droit à l'effacement : vide toute la base (duo compris, clé de couple comprise) et annule les rappels planifiés. La fiche partenaire part en dernier :
 * sa disparition ramène l'app à l'onboarding, quand le reste est déjà effacé.
 */
class DeleteAllUserDataUseCase
    @Inject
    constructor(
        private val partners: PartnerRepository,
        private val dates: ImportantDateRepository,
        private val ideas: IdeaRepository,
        private val tasks: HouseholdTaskRepository,
        private val attentions: AttentionLogRepository,
        private val coupleProfile: CoupleProfileRepository,
        private val reminders: ReminderScheduler,
        private val duo: DuoRepository,
        private val talks: TalkPrepRepository,
        private val rituals: RitualRepository,
        private val together: TogetherRepository,
        private val papers: PaperRepository,
        private val care: CareRepository,
        private val letters: LetterRepository,
        private val pauses: PauseRepository,
    ) {
        suspend operator fun invoke() {
            dates.deleteAll()
            ideas.deleteAll()
            tasks.deleteAll()
            attentions.deleteAll()
            coupleProfile.deleteAll()
            talks.deleteAll()
            rituals.deleteAll()
            together.deleteAll()
            papers.deleteAll()
            care.stop()
            letters.deleteAll()
            pauses.deleteAll()
            duo.deleteAll()
            reminders.reschedule(emptyList())
            reminders.clearShown()
            partners.deletePartner()
        }
    }
