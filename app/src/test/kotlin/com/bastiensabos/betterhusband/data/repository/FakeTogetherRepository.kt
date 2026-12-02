package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.model.TogetherItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeTogetherRepository(
    initial: List<TogetherItem> = emptyList(),
) : TogetherRepository {
    val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<TogetherItem>> = state

    override suspend fun add(
        text: String,
        createdOn: LocalDate,
    ) {
        val clean = text.trim().take(TogetherItem.MAX_TEXT_LENGTH)
        if (clean.isEmpty() || state.value.any { it.text.equals(clean, ignoreCase = true) }) return
        state.value = state.value + TogetherItem(nextId++, clean, createdOn)
    }

    override suspend fun markDone(
        id: Long,
        date: LocalDate,
        memory: String,
    ) {
        state.value = state.value.map { if (it.id == id) it.copy(doneOn = date, memory = memory.trim()) else it }
    }

    override suspend fun restore(item: TogetherItem) {
        if (state.value.any { it.id != item.id && it.text.equals(item.text, ignoreCase = true) }) return
        state.value = (state.value.filterNot { it.id == item.id } + item).sortedBy { it.id }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
