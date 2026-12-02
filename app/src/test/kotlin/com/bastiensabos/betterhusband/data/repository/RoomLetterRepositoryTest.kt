package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.LetterDao
import com.bastiensabos.betterhusband.data.local.entity.LetterEntity
import com.bastiensabos.betterhusband.domain.model.Letter
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RoomLetterRepositoryTest {
    private val dao = FakeLetterDao()
    private val repository = RoomLetterRepository(dao)
    private val today = LocalDate.of(2027, 1, 20)

    @Test
    fun `a letter is trimmed and cut, and refused when blank or not for later`() =
        runTest {
            assertThat(repository.add("   ", today, today.plusYears(1))).isNull()
            assertThat(repository.add("Pour plus tard", today, today)).isNull()
            repository.add("  Pour plus tard  ", today, today.plusYears(1))
            repository.add("x".repeat(6_000), today, today.plusDays(1))

            val bodies = repository.observeAll().first().map { it.body }
            assertThat(bodies).containsExactly("Pour plus tard", "x".repeat(Letter.MAX_BODY_LENGTH))
        }

    @Test
    fun `opening keeps the first day it was opened, and a removed letter comes back as it was`() =
        runTest {
            repository.add("Pour plus tard", today, today.plusDays(1))
            val letter = repository.observeAll().first().single()

            repository.markOpened(letter.id, today.plusDays(1))
            repository.markOpened(letter.id, today.plusDays(5))
            val opened = repository.observeAll().first().single()
            assertThat(opened.openedOn).isEqualTo(today.plusDays(1))

            repository.delete(opened.id)
            assertThat(repository.observeAll().first()).isEmpty()
            repository.restore(opened)
            assertThat(repository.observeAll().first()).containsExactly(opened)

            repository.deleteAll()
            assertThat(repository.observeAll().first()).isEmpty()
        }
}

private class FakeLetterDao : LetterDao {
    private val rows = MutableStateFlow<List<LetterEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<LetterEntity>> = rows

    override suspend fun upsert(entity: LetterEntity): Long {
        val row = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        rows.value = rows.value.filterNot { it.id == row.id } + row
        return row.id
    }

    override suspend fun markOpened(
        id: Long,
        date: LocalDate,
    ) {
        rows.value = rows.value.map { if (it.id == id && it.openedOn == null) it.copy(openedOn = date) else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}
