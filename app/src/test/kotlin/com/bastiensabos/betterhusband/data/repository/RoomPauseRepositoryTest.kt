package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.PausePeriodDao
import com.bastiensabos.betterhusband.data.local.entity.PausePeriodEntity
import com.bastiensabos.betterhusband.domain.PauseMath
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RoomPauseRepositoryTest {
    private val dao = FakePausePeriodDao()
    private val repository = RoomPauseRepository(dao)
    private val today = LocalDate.of(2027, 1, 20)

    @Test
    fun `two quick taps make one pause, and a new one replaces the running one`() =
        runTest {
            launch { repository.start(today, 7) }
            launch { repository.start(today, 7) }
            testScheduler.advanceUntilIdle()
            assertThat(repository.observeAll().first()).hasSize(1)

            repository.start(today, 30)

            val pauses = repository.observeAll().first()
            assertThat(pauses.single().until).isEqualTo(today.plusDays(29))
        }

    @Test
    fun `a new pause cuts the one begun earlier at yesterday instead of erasing it`() =
        runTest {
            repository.start(today.minusDays(3), 7)

            repository.start(today, 14)

            val pauses = repository.observeAll().first().sortedBy { it.startedOn }
            assertThat(pauses.map { it.startedOn to it.until })
                .containsExactly(today.minusDays(3) to today.minusDays(1), today to today.plusDays(13))
                .inOrder()
        }

    @Test
    fun `resuming keeps the days already paused, and everything can be erased`() =
        runTest {
            repository.start(today.minusDays(3), 7)

            repository.resume(today)

            val pause = repository.observeAll().first().single()
            assertThat(pause.until).isEqualTo(today.minusDays(1))
            assertThat(PauseMath.active(listOf(pause), today)).isNull()

            repository.deleteAll()
            assertThat(repository.observeAll().first()).isEmpty()
        }
}

private class FakePausePeriodDao : PausePeriodDao {
    private val rows = MutableStateFlow<List<PausePeriodEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<PausePeriodEntity>> = rows

    override suspend fun upsert(entity: PausePeriodEntity): Long {
        val row = if (entity.id == 0L) entity.copy(id = nextId++) else entity
        rows.value = rows.value.filterNot { it.id == row.id } + row
        return row.id
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}
