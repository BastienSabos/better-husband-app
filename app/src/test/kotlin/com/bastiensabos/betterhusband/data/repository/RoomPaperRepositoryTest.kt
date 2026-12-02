package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.PaperDao
import com.bastiensabos.betterhusband.data.local.entity.PaperEntity
import com.bastiensabos.betterhusband.domain.model.Paper
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RoomPaperRepositoryTest {
    private val dao = FakePaperDao()
    private val repository = RoomPaperRepository(dao)
    private val day = LocalDate.of(2027, 1, 20)

    @Test
    fun `a paper is trimmed and cut, and a blank title is not saved`() =
        runTest {
            assertThat(repository.save(Paper(title = "   ", dueOn = day))).isNull()
            val id = repository.save(Paper(title = "  Passeport  ", dueOn = day, note = "n".repeat(400)))

            val saved = repository.observeAll().first().single()
            assertThat(saved.id).isEqualTo(id)
            assertThat(saved.title).isEqualTo("Passeport")
            assertThat(saved.note).hasLength(Paper.MAX_NOTE_LENGTH)
        }

    @Test
    fun `handled moves a yearly paper to next year and removes a one-off one`() =
        runTest {
            repository.save(Paper(title = "Assurance habitation", dueOn = day, yearly = true))
            repository.save(Paper(title = "Passeport", dueOn = day))
            val (yearly, oneOff) = repository.observeAll().first()

            repository.markHandled(yearly, day)
            repository.markHandled(oneOff, day)

            assertThat(repository.observeAll().first()).containsExactly(yearly.copy(dueOn = day.plusYears(1)))
        }

    @Test
    fun `restore puts a paper back as it was and delete all clears the list`() =
        runTest {
            repository.save(Paper(title = "Passeport", dueOn = day))
            val paper = repository.observeAll().first().single()

            repository.delete(paper.id)
            repository.restore(paper)
            assertThat(repository.observeAll().first()).containsExactly(paper)

            repository.deleteAll()
            assertThat(repository.observeAll().first()).isEmpty()
        }

    private class FakePaperDao : PaperDao {
        private val state = MutableStateFlow<List<PaperEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<PaperEntity>> = state

        override suspend fun upsert(entity: PaperEntity): Long {
            val row = if (entity.id == 0L) entity.copy(id = nextId++) else entity
            state.value = (state.value.filterNot { it.id == row.id } + row).sortedWith(compareBy({ it.dueOn }, { it.id }))
            return row.id
        }

        override suspend fun delete(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }
}
