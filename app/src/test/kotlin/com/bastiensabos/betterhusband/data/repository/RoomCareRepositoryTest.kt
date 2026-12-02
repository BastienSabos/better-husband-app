package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.CareModeDao
import com.bastiensabos.betterhusband.data.local.entity.CareModeEntity
import com.bastiensabos.betterhusband.domain.CareMath
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class RoomCareRepositoryTest {
    private val dao = FakeCareModeDao()
    private val repository = RoomCareRepository(dao)

    @Test
    fun `starting keeps only the day, and starting again replaces it`() =
        runTest {
            assertThat(repository.observeSince().first()).isNull()

            repository.start(LocalDate.of(2027, 1, 20))
            repository.start(LocalDate.of(2027, 1, 22))

            assertThat(repository.observeSince().first()).isEqualTo(LocalDate.of(2027, 1, 22))
        }

    @Test
    fun `the day is erased once the mode has ended on its own, not before`() =
        runTest {
            val start = LocalDate.of(2027, 1, 1)
            repository.start(start)

            repository.clearIfExpired(start.plusDays(CareMath.MAX_DAYS - 1))
            assertThat(repository.observeSince().first()).isEqualTo(start)

            repository.clearIfExpired(start.plusDays(CareMath.MAX_DAYS))
            assertThat(repository.observeSince().first()).isNull()
        }

    @Test
    fun `stopping forgets the day`() =
        runTest {
            repository.start(LocalDate.of(2027, 1, 20))

            repository.stop()

            assertThat(repository.observeSince().first()).isNull()
        }
}

private class FakeCareModeDao : CareModeDao {
    private val row = MutableStateFlow<CareModeEntity?>(null)

    override fun observe(): Flow<CareModeEntity?> = row

    override suspend fun upsert(entity: CareModeEntity) {
        row.value = entity
    }

    override suspend fun deleteAll() {
        row.value = null
    }
}
