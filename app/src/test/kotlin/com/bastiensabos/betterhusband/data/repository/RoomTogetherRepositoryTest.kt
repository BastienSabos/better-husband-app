package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.TogetherItemDao
import com.bastiensabos.betterhusband.data.local.entity.TogetherItemEntity
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RoomTogetherRepositoryTest {
    private val dao = FakeTogetherItemDao()
    private val repository = RoomTogetherRepository(dao)
    private val day = LocalDate.of(2027, 1, 20)

    @Test
    fun `a text is trimmed, cut to its maximum length, and ignored when blank`() =
        runTest {
            repository.add("  Dormir sous la tente  ", day)
            repository.add("   ", day)
            repository.add("x".repeat(200), day)

            val texts = repository.observeAll().first().map { it.text }
            assertThat(texts).containsExactly("Dormir sous la tente", "x".repeat(TogetherItem.MAX_TEXT_LENGTH)).inOrder()
        }

    @Test
    fun `a thing already on the list is not added twice, whatever the case`() =
        runTest {
            launch { repository.add("Voir la mer en hiver", day) }
            launch { repository.add("voir la MER en hiver", day) }
            testScheduler.advanceUntilIdle()

            assertThat(repository.observeAll().first()).hasSize(1)
        }

    @Test
    fun `done keeps the date and a trimmed memory, and restore puts it back as it was`() =
        runTest {
            repository.add("Faire du kayak", day)
            val item = repository.observeAll().first().single()

            repository.markDone(item.id, day.plusDays(3), "  On a chaviré.  ")
            val done = repository.observeAll().first().single()
            assertThat(done.doneOn).isEqualTo(day.plusDays(3))
            assertThat(done.memory).isEqualTo("On a chaviré.")

            repository.restore(item)
            assertThat(repository.observeAll().first()).containsExactly(item)

            repository.delete(item.id)
            assertThat(repository.observeAll().first()).isEmpty()
            repository.restore(done)
            repository.deleteAll()
            assertThat(repository.observeAll().first()).isEmpty()
        }

    @Test
    fun `undo does not bring back a thing added again in the meantime`() =
        runTest {
            repository.add("Faire du kayak", day)
            val removed = repository.observeAll().first().single()
            repository.delete(removed.id)
            repository.add("Faire du kayak", day)

            repository.restore(removed)

            assertThat(repository.observeAll().first().map { it.text }).containsExactly("Faire du kayak")
        }

    @Test
    fun `a memory is cut to its maximum length`() =
        runTest {
            repository.add("Faire du kayak", day)
            val item = repository.observeAll().first().single()

            repository.markDone(item.id, day, "y".repeat(400))

            assertThat(
                repository
                    .observeAll()
                    .first()
                    .single()
                    .memory,
            ).hasLength(TogetherItem.MAX_MEMORY_LENGTH)
        }

    private class FakeTogetherItemDao : TogetherItemDao {
        private val state = MutableStateFlow<List<TogetherItemEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<TogetherItemEntity>> = state

        override suspend fun texts(): List<String> = state.value.map { it.text }

        override suspend fun textsExcept(id: Long): List<String> = state.value.filter { it.id != id }.map { it.text }

        override suspend fun upsert(entity: TogetherItemEntity): Long {
            val row = if (entity.id == 0L) entity.copy(id = nextId++) else entity
            state.value = (state.value.filterNot { it.id == row.id } + row).sortedBy { it.id }
            return row.id
        }

        override suspend fun setDone(
            id: Long,
            doneOn: LocalDate?,
            memory: String,
        ) {
            state.value = state.value.map { if (it.id == id) it.copy(doneOn = doneOn, memory = memory) else it }
        }

        override suspend fun delete(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }
}
