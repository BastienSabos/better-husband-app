package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.local.dao.TogetherItemDao
import com.bastiensabos.betterhusband.data.local.entity.TogetherItemEntity
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Les choses à faire ensemble, gardées sur ce téléphone. */
interface TogetherRepository {
    /** Dans l'ordre d'ajout. */
    fun observeAll(): Flow<List<TogetherItem>>

    /** Ajoute une chose à faire ; texte vide ou déjà présent (casse ignorée) : ne fait rien. */
    suspend fun add(
        text: String,
        createdOn: LocalDate,
    )

    /** Faite à [date], avec un mot pour s'en souvenir (vide accepté). */
    suspend fun markDone(
        id: Long,
        date: LocalDate,
        memory: String,
    )

    /**
     * Remet une chose telle qu'elle était (« Annuler » après une suppression ou un « C'est fait »), sauf si la même a été
     * rajoutée entre-temps.
     */
    suspend fun restore(item: TogetherItem)

    suspend fun delete(id: Long)

    suspend fun deleteAll()
}

@Singleton
class RoomTogetherRepository
    @Inject
    constructor(
        private val dao: TogetherItemDao,
    ) : TogetherRepository {
        // Lecture puis écriture : un double appui ne doit pas passer entre les deux.
        private val addLock = Mutex()

        override fun observeAll(): Flow<List<TogetherItem>> =
            dao.observeAll().map { rows -> rows.map { TogetherItem(it.id, it.text, it.createdOn, it.doneOn, it.memory) } }

        override suspend fun add(
            text: String,
            createdOn: LocalDate,
        ) {
            val clean = text.trim().take(TogetherItem.MAX_TEXT_LENGTH)
            if (clean.isEmpty()) return
            addLock.withLock {
                if (dao.texts().none { it.equals(clean, ignoreCase = true) }) {
                    dao.upsert(TogetherItemEntity(text = clean, createdOn = createdOn, doneOn = null, memory = ""))
                }
            }
        }

        override suspend fun markDone(
            id: Long,
            date: LocalDate,
            memory: String,
        ) = dao.setDone(id, date, memory.trim().take(TogetherItem.MAX_MEMORY_LENGTH))

        override suspend fun restore(item: TogetherItem) {
            addLock.withLock {
                if (dao.textsExcept(item.id).none { it.equals(item.text, ignoreCase = true) }) {
                    dao.upsert(TogetherItemEntity(item.id, item.text, item.createdOn, item.doneOn, item.memory))
                }
            }
        }

        override suspend fun delete(id: Long) = dao.delete(id)

        override suspend fun deleteAll() = dao.deleteAll()
    }

/** Idées de choses à faire ensemble (`res/values/together.xml`). */
interface TogetherSuggestions {
    fun suggestions(): List<String>
}

@Singleton
class ResourceTogetherSuggestions
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : TogetherSuggestions {
        override fun suggestions(): List<String> = context.resources.getStringArray(R.array.together_ideas).toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class TogetherRepositoryModule {
    @Binds
    abstract fun bindTogetherRepository(impl: RoomTogetherRepository): TogetherRepository

    @Binds
    abstract fun bindTogetherSuggestions(impl: ResourceTogetherSuggestions): TogetherSuggestions
}
