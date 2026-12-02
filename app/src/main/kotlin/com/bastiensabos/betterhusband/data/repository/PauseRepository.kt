package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.PausePeriodDao
import com.bastiensabos.betterhusband.data.local.entity.PausePeriodEntity
import com.bastiensabos.betterhusband.domain.PauseMath
import com.bastiensabos.betterhusband.domain.model.PausePeriod
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Le mode pause : les périodes où l'appli ne propose rien et où la série ne court pas. */
interface PauseRepository {
    fun observeAll(): Flow<List<PausePeriod>>

    /** Met en pause pour [days] jours à partir de [today] ; remplace une pause en cours. */
    suspend fun start(
        today: LocalDate,
        days: Long,
    )

    /** Reprend aujourd'hui : la pause en cours s'arrête hier, ou disparaît si elle commençait aujourd'hui. */
    suspend fun resume(today: LocalDate)

    /** Efface des pauses qui ne servent plus (voir [PauseMath.obsolete]). */
    suspend fun delete(periods: List<PausePeriod>)

    suspend fun deleteAll()
}

@Singleton
class RoomPauseRepository
    @Inject
    constructor(
        private val dao: PausePeriodDao,
    ) : PauseRepository {
        // Lire la pause en cours puis l'écrire : deux appuis rapides ne doivent pas créer deux pauses.
        private val lock = Mutex()

        override fun observeAll(): Flow<List<PausePeriod>> =
            dao.observeAll().map { rows -> rows.map { PausePeriod(it.id, it.startedOn, it.until) } }

        override suspend fun start(
            today: LocalDate,
            days: Long,
        ) = lock.withLock {
            endActive(today)
            val pause = PauseMath.start(today, days)
            dao.upsert(PausePeriodEntity(startedOn = pause.startedOn, until = pause.until))
            Unit
        }

        override suspend fun resume(today: LocalDate) = lock.withLock { endActive(today) }

        override suspend fun delete(periods: List<PausePeriod>) = periods.forEach { dao.delete(it.id) }

        override suspend fun deleteAll() = dao.deleteAll()

        private suspend fun endActive(today: LocalDate) {
            val active = PauseMath.active(observeAll().first(), today) ?: return
            val resumed = PauseMath.resumed(active, today)
            if (resumed == null) dao.delete(active.id) else dao.upsert(PausePeriodEntity(resumed.id, resumed.startedOn, resumed.until))
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class PauseRepositoryModule {
    @Binds
    abstract fun bindPauseRepository(impl: RoomPauseRepository): PauseRepository
}
