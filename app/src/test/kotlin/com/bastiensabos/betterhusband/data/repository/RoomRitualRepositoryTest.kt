package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.RitualDao
import com.bastiensabos.betterhusband.data.local.entity.RitualEntity
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RoomRitualRepositoryTest {
    private val dao = FakeRitualDao()
    private val repository = RoomRitualRepository(dao)
    private val day = LocalDate.of(2027, 1, 20)

    @Test
    fun `a title is trimmed, cut to its maximum length, and ignored when blank`() =
        runTest {
            repository.add("  Un café ensemble  ", RitualRhythm.DAILY, day)
            repository.add("   ", RitualRhythm.DAILY, day)
            repository.add("x".repeat(200), RitualRhythm.WEEKLY, day)

            val titles = repository.observeAll().first().map { it.title }
            assertThat(titles).containsExactly("Un café ensemble", "x".repeat(Ritual.MAX_TITLE_LENGTH)).inOrder()
        }

    @Test
    fun `a ritual already there is not added twice, whatever the case`() =
        runTest {
            launch { repository.add("Un café ensemble", RitualRhythm.DAILY, day) }
            launch { repository.add("un CAFÉ ensemble", RitualRhythm.WEEKLY, day) }
            testScheduler.advanceUntilIdle()

            assertThat(repository.observeAll().first()).hasSize(1)
        }

    @Test
    fun `done can be set and cleared, and a removed ritual comes back as it was`() =
        runTest {
            repository.add("Une balade", RitualRhythm.WEEKLY, day)
            val ritual = repository.observeAll().first().single()

            repository.setLastDone(ritual.id, day)
            val done = repository.observeAll().first().single()
            assertThat(done.lastDoneOn).isEqualTo(day)
            repository.setLastDone(ritual.id, null)
            assertThat(
                repository
                    .observeAll()
                    .first()
                    .single()
                    .lastDoneOn,
            ).isNull()

            repository.delete(ritual.id)
            assertThat(repository.observeAll().first()).isEmpty()
            repository.restore(done)
            assertThat(repository.observeAll().first()).containsExactly(done)

            repository.deleteAll()
            assertThat(repository.observeAll().first()).isEmpty()
        }

    @Test
    fun `undo does not bring back a ritual added again in the meantime`() =
        runTest {
            repository.add("Une balade", RitualRhythm.WEEKLY, day)
            val removed = repository.observeAll().first().single()
            repository.delete(removed.id)
            repository.add("Une balade", RitualRhythm.WEEKLY, day)

            repository.restore(removed)

            assertThat(repository.observeAll().first().map { it.title }).containsExactly("Une balade")
        }

    @Test
    fun `an unknown rhythm from a newer version is kept as weekly`() =
        runTest {
            dao.upsert(RitualEntity(title = "Un pique-nique", rhythm = "MONTHLY", createdOn = day, lastDoneOn = null))

            assertThat(
                repository
                    .observeAll()
                    .first()
                    .single()
                    .rhythm,
            ).isEqualTo(RitualRhythm.WEEKLY)
        }

    private class FakeRitualDao : RitualDao {
        private val state = MutableStateFlow<List<RitualEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<RitualEntity>> = state

        override suspend fun titles(): List<String> = state.value.map { it.title }

        override suspend fun titlesExcept(id: Long): List<String> = state.value.filter { it.id != id }.map { it.title }

        override suspend fun upsert(entity: RitualEntity): Long {
            val row = if (entity.id == 0L) entity.copy(id = nextId++) else entity
            state.value = (state.value.filterNot { it.id == row.id } + row).sortedBy { it.id }
            return row.id
        }

        override suspend fun setLastDone(
            id: Long,
            date: LocalDate?,
        ) {
            state.value = state.value.map { if (it.id == id) it.copy(lastDoneOn = date) else it }
        }

        override suspend fun delete(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }
}
