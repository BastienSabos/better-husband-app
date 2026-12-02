package com.bastiensabos.betterhusband.data.repository

import app.cash.turbine.test
import com.bastiensabos.betterhusband.data.local.dao.IdeaDao
import com.bastiensabos.betterhusband.data.local.entity.IdeaEntity
import com.bastiensabos.betterhusband.domain.model.IdeaCategory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RoomIdeaRepositoryTest {
    private val dao = FakeIdeaDao()
    private val clock = Clock.fixed(Instant.parse("2027-03-10T09:00:00Z"), ZoneOffset.UTC)
    private val repository = RoomIdeaRepository(dao, clock)

    @Test
    fun `added idea is dated now, trimmed and not done`() =
        runTest {
            val id = repository.add("  Pivoines  ", IdeaCategory.GIFT)

            repository.observeAll().test {
                val idea = awaitItem().single()
                assertThat(idea.id).isEqualTo(id)
                assertThat(idea.text).isEqualTo("Pivoines")
                assertThat(idea.category).isEqualTo(IdeaCategory.GIFT)
                assertThat(idea.createdAt).isEqualTo(Instant.parse("2027-03-10T09:00:00Z"))
                assertThat(idea.done).isFalse()
            }
        }

    @Test
    fun `update changes content and done flag`() =
        runTest {
            val id = repository.add("Resto", IdeaCategory.OUTING)

            repository.updateContent(id, " Resto italien ", IdeaCategory.ATTENTION)
            repository.setDone(id, true)

            repository.observeAll().test {
                val idea = awaitItem().single()
                assertThat(idea.text).isEqualTo("Resto italien")
                assertThat(idea.category).isEqualTo(IdeaCategory.ATTENTION)
                assertThat(idea.done).isTrue()
            }
        }

    @Test
    fun `unknown category falls back to attention and delete removes`() =
        runTest {
            dao.insert(IdeaEntity(text = "X", category = "FROM_THE_FUTURE", createdAt = 0, done = false))

            repository.observeAll().test {
                val idea = awaitItem().single()
                assertThat(idea.category).isEqualTo(IdeaCategory.ATTENTION)
                repository.delete(idea.id)
                assertThat(awaitItem()).isEmpty()
            }
        }

    @Test
    fun `taking care of a wish creates one private gift idea linked to it`() =
        runTest {
            val first = repository.addForWish(" Une soirée sans écran ", "wish-uid")
            val again = repository.addForWish("Une soirée sans écran", "wish-uid")

            assertThat(again).isEqualTo(first)
            val idea = repository.observeAll().first().single()
            assertThat(idea.text).isEqualTo("Une soirée sans écran")
            assertThat(idea.category).isEqualTo(IdeaCategory.GIFT)
            assertThat(idea.wishUid).isEqualTo("wish-uid")
        }

    @Test
    fun `undo keeps the link to the wish`() =
        runTest {
            val id = repository.addForWish("Un livre", "wish-uid")
            val idea = repository.observeAll().first().single()
            repository.delete(id)

            repository.restore(idea)

            assertThat(
                repository
                    .observeAll()
                    .first()
                    .single()
                    .wishUid,
            ).isEqualTo("wish-uid")
        }

    private class FakeIdeaDao : IdeaDao {
        private val state = MutableStateFlow<List<IdeaEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<IdeaEntity>> = state

        override suspend fun findById(id: Long): IdeaEntity? = state.value.firstOrNull { it.id == id }

        override suspend fun setGift(
            id: Long,
            boughtAt: Long?,
            hidingPlace: String?,
        ) {
            state.value = state.value.map { if (it.id == id) it.copy(boughtAt = boughtAt, hidingPlace = hidingPlace) else it }
        }

        override suspend fun findByWish(wishUid: String): IdeaEntity? = state.value.firstOrNull { it.wishUid == wishUid }

        override suspend fun insert(entity: IdeaEntity): Long {
            // Comme Room : un identifiant fourni est gardé (restauration), sinon le suivant.
            val id = if (entity.id != 0L) entity.id else nextId++
            state.value = state.value + entity.copy(id = id)
            return id
        }

        override suspend fun updateContent(
            id: Long,
            text: String,
            category: String,
        ) {
            state.value = state.value.map { if (it.id == id) it.copy(text = text, category = category) else it }
        }

        override suspend fun setDone(
            id: Long,
            done: Boolean,
        ) {
            state.value =
                state.value.map {
                    if (it.id == id) it.copy(done = done, hidingPlace = if (done) null else it.hidingPlace) else it
                }
        }

        override suspend fun delete(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }

    @Test
    fun `restore puts back the idea with its id, date and state`() =
        runTest {
            val id = repository.add("Pivoines", IdeaCategory.GIFT)
            repository.setDone(id, true)
            val idea = repository.observeAll().first().single()

            repository.delete(id)
            repository.restore(idea)

            assertThat(repository.observeAll().first()).containsExactly(idea)
        }

    @Test
    fun `a gift bought keeps its first purchase date and a trimmed hiding place`() =
        runTest {
            val id = repository.add("Montre", IdeaCategory.GIFT)

            repository.setGift(id, bought = true, hidingPlace = "  Armoire du haut ")
            repository.setGift(id, bought = true, hidingPlace = "Garage")

            val idea = repository.observeAll().first().single()
            assertThat(idea.boughtAt).isEqualTo(Instant.parse("2027-03-10T09:00:00Z"))
            assertThat(idea.hidingPlace).isEqualTo("Garage")
        }

    @Test
    fun `back to buy clears the date, a blank hiding place is cleared`() =
        runTest {
            val id = repository.add("Montre", IdeaCategory.GIFT)
            repository.setGift(id, bought = true, hidingPlace = "Garage")

            repository.setGift(id, bought = false, hidingPlace = "   ")

            val idea = repository.observeAll().first().single()
            assertThat(idea.boughtAt).isNull()
            assertThat(idea.hidingPlace).isNull()
        }

    @Test
    fun `restore keeps the gift tracking`() =
        runTest {
            val id = repository.add("Montre", IdeaCategory.GIFT)
            repository.setGift(id, bought = true, hidingPlace = "Garage")
            val idea = repository.observeAll().first().single()

            repository.delete(id)
            repository.restore(idea)

            assertThat(repository.observeAll().first()).containsExactly(idea)
        }

    @Test
    fun `a given gift forgets where it was hidden`() =
        runTest {
            val id = repository.add("Montre", IdeaCategory.GIFT)
            repository.setGift(id, bought = true, hidingPlace = "Garage")

            repository.setDone(id, true)

            assertThat(
                repository
                    .observeAll()
                    .first()
                    .single()
                    .hidingPlace,
            ).isNull()
        }
}
