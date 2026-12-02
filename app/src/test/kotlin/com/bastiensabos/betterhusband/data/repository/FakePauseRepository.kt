package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.PauseMath
import com.bastiensabos.betterhusband.domain.model.PausePeriod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakePauseRepository(
    initial: List<PausePeriod> = emptyList(),
) : PauseRepository {
    val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<PausePeriod>> = state

    override suspend fun start(
        today: LocalDate,
        days: Long,
    ) {
        resume(today)
        state.value = state.value + PauseMath.start(today, days).copy(id = nextId++)
    }

    override suspend fun resume(today: LocalDate) {
        val active = PauseMath.active(state.value, today) ?: return
        val resumed = PauseMath.resumed(active, today)
        state.value = state.value.filterNot { it.id == active.id } + listOfNotNull(resumed)
    }

    override suspend fun delete(periods: List<PausePeriod>) {
        val ids = periods.map { it.id }.toSet()
        state.value = state.value.filterNot { it.id in ids }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
