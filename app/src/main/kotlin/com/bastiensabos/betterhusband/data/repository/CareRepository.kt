package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.local.dao.CareModeDao
import com.bastiensabos.betterhusband.data.local.entity.CareModeEntity
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** « Quand l'autre est malade » : le jour où le mode a commencé, ou `null`. Aucun détail de santé n'est noté. */
interface CareRepository {
    fun observeSince(): Flow<LocalDate?>

    suspend fun start(date: LocalDate)

    /** Arrête le mode (« va mieux »). Sert aussi à tout effacer. */
    suspend fun stop()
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
