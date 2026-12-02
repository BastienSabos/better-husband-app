package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.local.dao.CareModeDao
import com.bastiensabos.betterhusband.data.local.entity.CareModeEntity
import com.bastiensabos.betterhusband.domain.CareMath
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * « Quand l'autre est malade » : le jour où le mode a commencé, ou `null`. Aucun détail sur la maladie n'est noté, et ce
 * jour s'efface à l'arrêt du mode ou au plus tard après [CareMath.MAX_DAYS] jours.
 */
interface CareRepository {
    fun observeSince(): Flow<LocalDate?>

    suspend fun start(date: LocalDate)

    /** Arrête le mode (« va mieux »). Sert aussi à tout effacer. */
    suspend fun stop()

    /** Efface le jour de début une fois le mode terminé de lui-même : il ne sert plus à rien. */
    suspend fun clearIfExpired(today: LocalDate)
}

@Singleton
class RoomCareRepository
    @Inject
    constructor(
        private val dao: CareModeDao,
    ) : CareRepository {
        override fun observeSince(): Flow<LocalDate?> = dao.observe().map { it?.startedOn }

        override suspend fun start(date: LocalDate) = dao.upsert(CareModeEntity(startedOn = date))

        override suspend fun stop() = dao.deleteAll()

        override suspend fun clearIfExpired(today: LocalDate) {
            val since = dao.observe().first()?.startedOn ?: return
            if (!CareMath.isActive(since, today)) dao.deleteAll()
        }
    }

/** Gestes pour un ou une partenaire malade (`res/values/care.xml`). */
interface CareGestures {
    fun all(): List<String>
}

@Singleton
class ResourceCareGestures
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : CareGestures {
        override fun all(): List<String> = context.resources.getStringArray(R.array.care_gestures).toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class CareRepositoryModule {
    @Binds
    abstract fun bindCareRepository(impl: RoomCareRepository): CareRepository

    @Binds
    abstract fun bindCareGestures(impl: ResourceCareGestures): CareGestures
}
