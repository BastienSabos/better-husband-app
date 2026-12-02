package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.LetterMath
import com.bastiensabos.betterhusband.domain.model.Letter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeLetterRepository(
    initial: List<Letter> = emptyList(),
) : LetterRepository {
    val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<Letter>> = state

    override suspend fun add(
        body: String,
        writtenOn: LocalDate,
        openOn: LocalDate,
    ): Long? {
        val text = body.trim().take(Letter.MAX_BODY_LENGTH)
        if (text.isEmpty() || !LetterMath.isValidOpenOn(openOn, writtenOn)) return null
        val id = nextId++
        state.value = state.value + Letter(id, text, writtenOn, openOn)
        return id
    }

    override suspend fun markOpened(
        id: Long,
        date: LocalDate,
    ) {
        state.value = state.value.map { if (it.id == id && it.openedOn == null) it.copy(openedOn = date) else it }
    }

    override suspend fun restore(letter: Letter) {
        state.value = state.value.filterNot { it.id == letter.id } + letter
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }
}
