package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.TalkPrepDao
import com.bastiensabos.betterhusband.data.local.entity.TalkPrepEntity
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RoomTalkPrepRepositoryTest {
    private val now = Instant.parse("2027-01-20T09:00:00Z")
    private val dao = FakeTalkPrepDao()
    private val repository = RoomTalkPrepRepository(dao, Clock.fixed(now, ZoneOffset.UTC))

    @Test
    fun `a new preparation is dated now and its answers are trimmed`() =
        runTest {
            val id = repository.save(TalkPrep(topic = " Les vacances ", request = " Une semaine à nous ", createdAt = Instant.EPOCH))

            val saved = repository.observeAll().first().single()
            assertThat(saved.id).isEqualTo(id)
            assertThat(saved.topic).isEqualTo("Les vacances")
            assertThat(saved.request).isEqualTo("Une semaine à nous")
            assertThat(saved.createdAt).isEqualTo(now)
            assertThat(saved.done).isFalse()
        }

    @Test
    fun `an edit keeps the creation date`() =
        runTest {
            val created = Instant.parse("2027-01-02T10:00:00Z")
            dao.upsert(TalkPrepEntity(7, "Les écrans", "", "", "", "", created.toEpochMilli(), done = false))

            repository.save(TalkPrep(id = 7, topic = "Les écrans le soir", createdAt = created, done = true))

            val saved = repository.observeAll().first().single()
            assertThat(saved.topic).isEqualTo("Les écrans le soir")
            assertThat(saved.createdAt).isEqualTo(created)
            assertThat(saved.done).isTrue()
        }

    @Test
    fun `a preparation without a topic is not saved`() =
        runTest {
            assertThat(repository.save(TalkPrep(topic = "  ", feeling = "Du stress", createdAt = now))).isNull()
            assertThat(repository.observeAll().first()).isEmpty()
        }

    @Test
    fun `restore puts back a deleted preparation as it was`() =
        runTest {
            val id = repository.save(TalkPrep(topic = "Le budget", createdAt = now)) ?: error("not saved")
            val prep = repository.observeAll().first().single()

            repository.delete(id)
            assertThat(repository.observeAll().first()).isEmpty()
            repository.restore(prep)

            assertThat(repository.observeAll().first()).containsExactly(prep)
        }
}

private class FakeTalkPrepDao : TalkPrepDao {
    private val rows = MutableStateFlow(emptyList<TalkPrepEntity>())
    private var nextId = 1L

    override fun observeAll(): Flow<List<TalkPrepEntity>> =
        rows.map { list -> list.sortedWith(compareBy<TalkPrepEntity> { it.done }.thenByDescending { it.createdAt }) }

    override suspend fun findById(id: Long): TalkPrepEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun upsert(entity: TalkPrepEntity): Long {
        val id = if (entity.id == 0L) nextId++ else entity.id.also { nextId = maxOf(nextId, it + 1) }
        rows.value = rows.value.filterNot { it.id == id } + entity.copy(id = id)
        return id
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}
