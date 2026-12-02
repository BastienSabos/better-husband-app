package com.bastiensabos.betterhusband.data.work

import com.bastiensabos.betterhusband.data.repository.LetterRepository
import com.bastiensabos.betterhusband.data.repository.PaperRepository
import com.bastiensabos.betterhusband.di.ApplicationScope
import com.bastiensabos.betterhusband.domain.ObserveUpcomingDatesUseCase
import com.bastiensabos.betterhusband.domain.PlannedReminder
import com.bastiensabos.betterhusband.domain.ReminderPlanner
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.domain.model.UpcomingDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Garde les rappels planifiés alignés avec les dates, les papiers et les lettres : à chaque changement, au lancement et chaque jour. */
@Singleton
class ReminderSync
    @Inject
    constructor(
        private val observeUpcomingDates: ObserveUpcomingDatesUseCase,
        private val papers: PaperRepository,
        private val letters: LetterRepository,
        private val planner: ReminderPlanner,
        private val scheduler: ReminderScheduler,
        @ApplicationScope private val scope: CoroutineScope,
    ) {
        fun start() {
            scheduler.ensureDailySync()
            scope.launch {
                combine(observeUpcomingDates(), papers.observeAll(), letters.observeAll(), ::plan)
                    .distinctUntilChanged()
                    .collect(scheduler::reschedule)
            }
        }

        suspend fun syncOnce() {
            scheduler.reschedule(plan(observeUpcomingDates().first(), papers.observeAll().first(), letters.observeAll().first()))
        }

        private fun plan(
            dates: List<UpcomingDate>,
            papers: List<Paper>,
            letters: List<Letter>,
        ): List<PlannedReminder> =
            (planner.plan(dates) + planner.planPapers(papers) + planner.planLetters(letters)).sortedBy { it.triggerAt }
    }
