package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.model.TalkPrep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTalkPrepRepository(
    initial: List<TalkPrep> = emptyList(),
) : TalkPrepRepository {
    val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<TalkPrep>> = state

    override suspend fun save(prep: TalkPrep): Long? {
        if (prep.topic.isBlank()) return null
        val id = if (prep.id == 0L) nextId++ else prep.id
        state.value = state.value.filterNot { it.id == id } + prep.copy(id = id, topic = prep.topic.trim())
        return id
    }

    override suspend fun restore(prep: TalkPrep) {
        state.value = state.value.filterNot { it.id == prep.id } + prep
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
