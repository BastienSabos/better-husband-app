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
        val clean = title.trim().take(Ritual.MAX_TITLE_LENGTH)
        if (clean.isEmpty() || state.value.any { it.title.equals(clean, ignoreCase = true) }) return
        state.value = state.value + Ritual(nextId++, clean, rhythm, createdOn)
    }

    override suspend fun setLastDone(
        id: Long,
        date: LocalDate?,
    ) {
        state.value = state.value.map { if (it.id == id) it.copy(lastDoneOn = date) else it }
    }

    override suspend fun restore(ritual: Ritual) {
        if (state.value.any { it.id != ritual.id && it.title.equals(ritual.title, ignoreCase = true) }) return
        state.value = (state.value.filterNot { it.id == ritual.id } + ritual).sortedBy { it.id }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
