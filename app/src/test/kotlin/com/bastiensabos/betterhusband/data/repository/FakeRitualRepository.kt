package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeRitualRepository(
    initial: List<Ritual> = emptyList(),
) : RitualRepository {
    val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<Ritual>> = state

    override suspend fun add(
        title: String,
        rhythm: RitualRhythm,
        createdOn: LocalDate,
    ) {
        if (title.isBlank()) return
        state.value = state.value + Ritual(nextId++, title.trim(), rhythm, createdOn)
    }

    override suspend fun setLastDone(
        id: Long,
        date: LocalDate?,
    ) {
        state.value = state.value.map { if (it.id == id) it.copy(lastDoneOn = date) else it }
    }

    override suspend fun restore(ritual: Ritual) {
        state.value = (state.value.filterNot { it.id == ritual.id } + ritual).sortedBy { it.id }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
