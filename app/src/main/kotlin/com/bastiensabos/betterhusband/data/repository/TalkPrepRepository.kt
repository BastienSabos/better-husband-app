package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.data.local.dao.TalkPrepDao
import com.bastiensabos.betterhusband.data.local.entity.TalkPrepEntity
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Discussions préparées à l'avance. Elles restent sur le téléphone : aucune n'entre dans le mode duo. */
interface TalkPrepRepository {
    /** Les discussions à venir d'abord, la plus récente en tête. */
    fun observeAll(): Flow<List<TalkPrep>>

    /** Crée (id = 0, datée de maintenant) ou met à jour une fiche, et retourne son identifiant. Sujet vide : ne fait rien. */
    suspend fun save(prep: TalkPrep): Long?

    /** Remet une fiche supprimée telle quelle (« Annuler »). */
    suspend fun restore(prep: TalkPrep)

    suspend fun delete(id: Long)

    suspend fun deleteAll()
}

@Singleton
class RoomTalkPrepRepository
    @Inject
    constructor(
        private val dao: TalkPrepDao,
        private val clock: Clock,
    ) : TalkPrepRepository {
        override fun observeAll(): Flow<List<TalkPrep>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

        override suspend fun save(prep: TalkPrep): Long? {
            if (prep.topic.isBlank()) return null
            val createdAt = if (prep.id == 0L) Instant.now(clock) else prep.createdAt
            return dao.upsert(prep.copy(createdAt = createdAt).toEntity())
        }

        override suspend fun restore(prep: TalkPrep) {
            dao.upsert(prep.toEntity())
        }

        override suspend fun delete(id: Long) = dao.delete(id)

        override suspend fun deleteAll() = dao.deleteAll()
    }

internal fun TalkPrepEntity.toDomain() =
    TalkPrep(
        id = id,
        topic = topic,
        feeling = feeling,
        need = need,
        request = request,
        moment = moment,
        createdAt = Instant.ofEpochMilli(createdAt),
        done = done,
    )

internal fun TalkPrep.toEntity() =
    TalkPrepEntity(
        id = id,
        topic = topic.trim(),
        feeling = feeling.trim(),
        need = need.trim(),
        request = request.trim(),
        moment = moment.trim(),
        createdAt = createdAt.toEpochMilli(),
        done = done,
    )

@Module
@InstallIn(SingletonComponent::class)
abstract class TalkPrepRepositoryModule {
    @Binds
    abstract fun bindTalkPrepRepository(impl: RoomTalkPrepRepository): TalkPrepRepository
}
