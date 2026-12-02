package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.local.dao.RitualDao
import com.bastiensabos.betterhusband.data.local.entity.RitualEntity
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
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

/** Les rituels du couple, gardés sur ce téléphone. */
interface RitualRepository {
    /** Dans l'ordre d'ajout. */
    fun observeAll(): Flow<List<Ritual>>

    /** Ajoute un rituel ; titre vide ou déjà présent (casse ignorée) : ne fait rien. */
    suspend fun add(
        title: String,
        rhythm: RitualRhythm,
        createdOn: LocalDate,
    )

    /** Fait à [date], ou décoché avec `null`. */
    suspend fun setLastDone(
        id: Long,
        date: LocalDate?,
    )

    /** Remet un rituel supprimé tel quel (« Annuler »), sauf si le même a été rajouté entre-temps. */
    suspend fun restore(ritual: Ritual)

    suspend fun delete(id: Long)

    suspend fun deleteAll()
}

@Singleton
class RoomRitualRepository
    @Inject
    constructor(
        private val dao: RitualDao,
    ) : RitualRepository {
        // Lecture puis écriture : un double appui ne doit pas passer entre les deux.
        private val addLock = Mutex()

        override fun observeAll(): Flow<List<Ritual>> =
            dao.observeAll().map { rows ->
                rows.map {
                    Ritual(
                        id = it.id,
                        title = it.title,
                        // Rythme inconnu (base plus récente) : gardé comme rituel de la semaine plutôt que perdu.
                        rhythm = RitualRhythm.entries.firstOrNull { rhythm -> rhythm.name == it.rhythm } ?: RitualRhythm.WEEKLY,
                        createdOn = it.createdOn,
                        lastDoneOn = it.lastDoneOn,
                    )
                }
            }

        override suspend fun add(
            title: String,
            rhythm: RitualRhythm,
            createdOn: LocalDate,
        ) {
            val clean = title.trim().take(Ritual.MAX_TITLE_LENGTH)
            if (clean.isEmpty()) return
            addLock.withLock {
                if (dao.titles().none { it.equals(clean, ignoreCase = true) }) {
                    dao.upsert(RitualEntity(title = clean, rhythm = rhythm.name, createdOn = createdOn, lastDoneOn = null))
                }
            }
        }

        override suspend fun setLastDone(
            id: Long,
            date: LocalDate?,
        ) = dao.setLastDone(id, date)

        override suspend fun restore(ritual: Ritual) {
            addLock.withLock {
                if (dao.titlesExcept(ritual.id).none { it.equals(ritual.title, ignoreCase = true) }) {
                    dao.upsert(RitualEntity(ritual.id, ritual.title, ritual.rhythm.name, ritual.createdOn, ritual.lastDoneOn))
                }
            }
        }

        override suspend fun delete(id: Long) = dao.delete(id)

        override suspend fun deleteAll() = dao.deleteAll()
    }

/** Rituels proposés (`res/values/rituals.xml`), par rythme. */
interface RitualSuggestions {
    fun suggestions(rhythm: RitualRhythm): List<String>
}

@Singleton
class ResourceRitualSuggestions
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : RitualSuggestions {
        override fun suggestions(rhythm: RitualRhythm): List<String> =
            context.resources
                .getStringArray(if (rhythm == RitualRhythm.DAILY) R.array.rituals_daily else R.array.rituals_weekly)
                .toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class RitualRepositoryModule {
    @Binds
    abstract fun bindRitualRepository(impl: RoomRitualRepository): RitualRepository

    @Binds
    abstract fun bindRitualSuggestions(impl: ResourceRitualSuggestions): RitualSuggestions
}
