package com.bastiensabos.betterhusband.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bastiensabos.betterhusband.data.repository.PaperRepository
import com.bastiensabos.betterhusband.domain.ObserveUpcomingDatesUseCase
import com.bastiensabos.betterhusband.domain.ReminderPlanner
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

/** Worker fin : retrouve la date ou le papier dans la base chiffrée puis délègue l'affichage à [ReminderNotifier]. */
@HiltWorker
class DateReminderWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val observeUpcomingDates: ObserveUpcomingDatesUseCase,
        private val papers: PaperRepository,
        private val notifier: ReminderNotifier,
        private val clock: Clock,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val dateKey = inputData.getString(KEY_DATE) ?: return Result.failure()
            val offset = inputData.getInt(KEY_OFFSET, -1)
            if (offset < 0) return Result.failure()
            // Date ou papier supprimé, déplacé ou réglé depuis la planification : on n'envoie rien.
            if (dateKey.startsWith(ReminderPlanner.PAPER_KEY_PREFIX)) {
                ReminderPlanner
                    .selectDuePaper(papers.observeAll().first(), dateKey, offset, LocalDate.now(clock))
                    ?.let { notifier.notifyPaper(it, offset) }
            } else {
                ReminderPlanner.selectDue(observeUpcomingDates().first(), dateKey, offset)?.let { notifier.notify(it, offset) }
            }
            return Result.success()
        }

        companion object {
            const val KEY_DATE = "date_key"
            const val KEY_OFFSET = "offset_days"
        }
    }
