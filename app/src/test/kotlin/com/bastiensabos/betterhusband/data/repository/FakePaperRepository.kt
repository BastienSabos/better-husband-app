package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.PaperMath
import com.bastiensabos.betterhusband.domain.model.Paper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakePaperRepository(
    initial: List<Paper> = emptyList(),
) : PaperRepository {
    val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<Paper>> = state

    override suspend fun save(paper: Paper): Long? {
        if (paper.title.isBlank()) return null
        val saved = if (paper.id == 0L) paper.copy(id = nextId++, title = paper.title.trim()) else paper.copy(title = paper.title.trim())
        restore(saved)
        return saved.id
    }

    override suspend fun markHandled(
        paper: Paper,
        today: LocalDate,
    ) {
        val next = PaperMath.afterHandled(paper, today)
        if (next == null) delete(paper.id) else restore(next)
    }

    override suspend fun restore(paper: Paper) {
        state.value = PaperMath.sorted(state.value.filterNot { it.id == paper.id } + paper)
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
