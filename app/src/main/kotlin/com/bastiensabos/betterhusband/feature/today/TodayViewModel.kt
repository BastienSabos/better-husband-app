package com.bastiensabos.betterhusband.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.AttentionBank
import com.bastiensabos.betterhusband.data.repository.AttentionLogRepository
import com.bastiensabos.betterhusband.data.repository.CareGestures
import com.bastiensabos.betterhusband.data.repository.CareRepository
import com.bastiensabos.betterhusband.data.repository.CoupleProfileRepository
import com.bastiensabos.betterhusband.data.repository.HouseholdTaskRepository
import com.bastiensabos.betterhusband.data.repository.IdeaRepository
import com.bastiensabos.betterhusband.data.repository.PartnerRepository
import com.bastiensabos.betterhusband.data.repository.PauseRepository
import com.bastiensabos.betterhusband.data.repository.RitualRepository
import com.bastiensabos.betterhusband.domain.AttentionCatalog
import com.bastiensabos.betterhusband.domain.AttentionContext
import com.bastiensabos.betterhusband.domain.AttentionGroup
import com.bastiensabos.betterhusband.domain.AttentionPicker
import com.bastiensabos.betterhusband.domain.CareMath
import com.bastiensabos.betterhusband.domain.IdeaSuggestions
import com.bastiensabos.betterhusband.domain.MomentCalendar
import com.bastiensabos.betterhusband.domain.ObserveUpcomingDatesUseCase
import com.bastiensabos.betterhusband.domain.PauseMath
import com.bastiensabos.betterhusband.domain.RitualMath
import com.bastiensabos.betterhusband.domain.StreakMath
import com.bastiensabos.betterhusband.domain.TaskMath
import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.AttentionReaction
import com.bastiensabos.betterhusband.domain.model.CoupleProfile
import com.bastiensabos.betterhusband.domain.model.HouseholdTask
import com.bastiensabos.betterhusband.domain.model.Idea
import com.bastiensabos.betterhusband.domain.model.Partner
import com.bastiensabos.betterhusband.domain.model.PausePeriod
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.bastiensabos.betterhusband.ui.component.UndoNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.Period
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Flux du jour : une attention suggérée, les tâches du foyer à faire, la prochaine date à préparer (avec les idées
 * du carnet qui peuvent servir), et la série.
 * L'attention du jour est choisie une fois (au premier affichage de la journée) puis conservée dans l'historique.
 * Autour d'un temps fort (anniversaire, Saint-Valentin, Noël…), elle vient des idées de ce temps fort.
 */
@HiltViewModel
class TodayViewModel
    @Inject
    constructor(
        private val attentionLog: AttentionLogRepository,
        private val taskRepository: HouseholdTaskRepository,
        private val partnerRepository: PartnerRepository,
        private val ideaRepository: IdeaRepository,
        private val coupleProfile: CoupleProfileRepository,
        private val rituals: RitualRepository,
        private val care: CareRepository,
        private val careGestures: CareGestures,
        private val pauses: PauseRepository,
        private val observeUpcomingDates: ObserveUpcomingDatesUseCase,
        private val bank: AttentionBank,
        private val clock: Clock,
    ) : ViewModel() {
        /** Attentions déjà écartées aujourd'hui avec « Autre idée » : on ne les reproposera pas. */
        private val swapped = MutableStateFlow<Set<Int>>(emptySet())

        /**
         * Le jour affiché. Il ne change que par [refreshDay] (retour au premier plan, minuit, une action) : tout l'écran
         * se recalcule alors pour ce jour, et l'attention du nouveau jour est tirée.
         */
        private val day = MutableStateFlow(LocalDate.now(clock))

        private val undo = MutableStateFlow<UndoNotice?>(null)

        /** Les gestes du mode « malade », lus une fois. */
        private val careBank by lazy { careGestures.all() }

        /** La tâche telle qu'elle était avant d'être cochée, tant que « Annuler » est proposé. */
        private var checkedTask: HouseholdTask? = null

        init {
            viewModelScope.launch {
                day.collectLatest { today ->
                    care.clearIfExpired(today)
                    val log = attentionLog.observeAll().first()
                    val periods = pauses.observeAll().first()
                    pauses.delete(PauseMath.obsolete(periods, log.filter { it.done }.map { it.date }.toSet(), today))
                    if (log.none { it.date == today }) {
                        swapped.value = emptySet()
                        attentionLog.save(AttentionLogEntry(today, pickFor(today, log, emptySet())))
                    }
                }
            }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<TodayUiState> =
            combine(
                day,
                attentionLog.observeAll(),
                taskRepository.observeAll(),
                // Les « dans N jours » se recalculent quand le jour change.
                day.flatMapLatest { observeUpcomingDates() },
                combine(
                    coupleProfile.observe(),
                    partnerRepository.observePartner(),
                    ideaRepository.observeAll(),
                    // Plus de cinq flux : l'annulation, le mode « malade » et les pauses arrivent ensemble.
                    combine(undo, care.observeSince(), pauses.observeAll(), ::UndoAndCare),
                    rituals.observeAll(),
                ) { profile, partner, ideas, undoAndCare, ritualList ->
                    Extras(profile, partner, ideas, undoAndCare.undo, ritualList, undoAndCare.careSince, undoAndCare.pauses)
                },
            ) { today, log, tasks, dates, extras ->
                val profile = extras.profile
                val partner = extras.partner
                val ideas = extras.ideas
                val undoNotice = extras.undo
                val ritualList = extras.rituals
                val entry = log.lastOrNull { it.date == today }
                if (entry == null) {
                    TodayUiState.Loading
                } else {
                    val doneDays = log.filter { it.done }.map { it.date }.toSet()
                    val nextDate = dates.firstOrNull { it.daysUntil <= NEXT_DATE_WINDOW_DAYS }
                    val due = TaskMath.sorted(tasks.filter { TaskMath.isDue(it, today) }, today)
                    TodayUiState.Ready(
                        date = today,
                        attention = AttentionCard(bank.text(entry.attentionId), entry.done, entry.reaction),
                        tasks = due.take(MAX_TASKS).map { TodayTask(it.id, it.title, TaskMath.daysOverdue(it, today)) },
                        moreTasks = (due.size - MAX_TASKS).coerceAtLeast(0),
                        nextDate = nextDate,
                        nextDateIdeas = nextDate?.let { IdeaSuggestions.forDate(ideas, it.kind).map { idea -> idea.text } }.orEmpty(),
                        streak = StreakMath.current(doneDays, today, PauseMath.pausedDays(extras.pauses, today)),
                        pausedUntil = PauseMath.active(extras.pauses, today)?.until,
                        week = StreakMath.week(doneDays, today),
                        suggestCoupleProfile = profile == CoupleProfile(),
                        partnerName = partner?.firstName,
                        undo = undoNotice,
                        rituals =
                            RitualMath.sorted(ritualList).map {
                                TodayRitual(it.id, it.title, it.rhythm == RitualRhythm.WEEKLY, RitualMath.isDoneFor(it, today))
                            },
                        careGesture =
                            if (CareMath.isActive(extras.careSince, today)) {
                                CareMath.gestures(careBank, today, page = 0, count = 1).firstOrNull()
                            } else {
                                null
                            },
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TodayUiState.Loading)

        /** À appeler au retour au premier plan et à minuit : passe au nouveau jour s'il a changé. */
        fun refreshDay() {
            day.value = LocalDate.now(clock)
        }

        /** Millisecondes jusqu'au prochain minuit, pour que l'écran resté ouvert passe au jour suivant. */
        fun millisUntilNextDay(): Long {
            val now = ZonedDateTime.now(clock)
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            return Duration.between(now, midnight).toMillis().coerceAtLeast(1)
        }

        fun onAttentionDone(done: Boolean) {
            refreshDay()
            viewModelScope.launch { attentionLog.setDone(day.value, done) }
        }

        /** « Et de son côté ? » : le retour sur l'attention faite aujourd'hui, qui oriente les prochains tirages. */
        fun onAttentionReaction(reaction: AttentionReaction?) {
            refreshDay()
            viewModelScope.launch { attentionLog.setReaction(day.value, reaction) }
        }

        /** « Autre idée » : remplace l'attention du jour par une autre, tant qu'elle n'est pas faite. */
        fun onOtherAttention() {
            refreshDay()
            viewModelScope.launch {
                val today = day.value
                val log = attentionLog.observeAll().first()
                val current = log.lastOrNull { it.date == today } ?: return@launch
                if (current.done) return@launch
                val skipped = swapped.value + current.attentionId
                swapped.value = skipped
                attentionLog.save(AttentionLogEntry(today, pickFor(today, log, skipped)))
            }
        }

        /** Sortir du mode pause avant la date prévue. */
        fun onResumePause() {
            refreshDay()
            viewModelScope.launch { pauses.resume(day.value) }
        }

        /** Coche ou décoche un rituel pour aujourd'hui (ou cette semaine). */
        fun onRitualDone(
            id: Long,
            done: Boolean,
        ) {
            refreshDay()
            viewModelScope.launch { rituals.setLastDone(id, if (done) day.value else null) }
        }

        fun onTaskDone(id: Long) {
            refreshDay()
            viewModelScope.launch {
                checkedTask = taskRepository.observeAll().first().firstOrNull { it.id == id }
                taskRepository.setLastDone(id, day.value)
                undo.value = UndoNotice(R.string.today_task_done, id)
            }
        }

        /** Décoche la tâche : elle retrouve sa dernière date faite, donc revient dans la liste. */
        fun onUndo() {
            val task = checkedTask ?: return
            checkedTask = null
            undo.value = null
            viewModelScope.launch { taskRepository.save(task) }
        }

        fun onUndoDismissed() {
            checkedTask = null
            undo.value = null
        }

        private suspend fun pickFor(
            today: LocalDate,
            allLog: List<AttentionLogEntry>,
            skipped: Set<Int>,
        ): Int {
            val log = PauseMath.withoutUnseen(allLog, pauses.observeAll().first(), today)
            val recent = AttentionPicker.recentIds(log, today)
            // Celles au retour mitigé ces six derniers mois : écartées tant qu'il reste mieux.
            val lukewarm = AttentionPicker.lukewarmIds(log, today)
            val profile = coupleProfile.observe().first()
            val moments = MomentCalendar.priorityGroups(observeUpcomingDates().first(), profile.kids, today)
            // Un temps fort passe devant le tirage ; une fois toutes ses idées écartées, on revient au tirage habituel.
            val pool =
                MomentCalendar
                    .priorityIds(bank.groupSizes, moments)
                    .filterNot { it in skipped }
                    .ifEmpty { eligibleIds(today, profile) }
            return AttentionPicker.pick(today, pool, recent, skipped, lukewarm)
        }

        /** Les attentions qui conviennent aujourd'hui ; si aucune ne convient, toute la banque commune. */
        private suspend fun eligibleIds(
            today: LocalDate,
            profile: CoupleProfile,
        ): List<Int> {
            val partner = partnerRepository.observePartner().first()
            val years = partner?.relationshipStart?.let { Period.between(it, today).years }
            val context =
                AttentionContext(
                    profile = profile,
                    relationshipYears = years,
                    month = today.month,
                    addressForm = partner?.addressForm,
                )
            val eligible = AttentionCatalog.eligibleIds(bank.groupSizes, context)
            return eligible.ifEmpty { (0 until (bank.groupSizes[AttentionGroup.EVERYONE] ?: 0)).toList() }
        }

        private data class UndoAndCare(
            val undo: UndoNotice?,
            val careSince: LocalDate?,
            val pauses: List<PausePeriod>,
        )

        private data class Extras(
            val profile: CoupleProfile,
            val partner: Partner?,
            val ideas: List<Idea>,
            val undo: UndoNotice?,
            val rituals: List<Ritual>,
            val careSince: LocalDate?,
            val pauses: List<PausePeriod>,
        )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val MAX_TASKS = 3
            const val NEXT_DATE_WINDOW_DAYS = 30L
        }
    }
