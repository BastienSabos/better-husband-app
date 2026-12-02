package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.local.dao.PaperDao
import com.bastiensabos.betterhusband.data.local.entity.PaperEntity
import com.bastiensabos.betterhusband.domain.PaperMath
import com.bastiensabos.betterhusband.domain.model.Paper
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

/** Les papiers du foyer et leurs échéances, gardés sur ce téléphone. */
interface PaperRepository {
    /** Les plus proches d'abord. */
    fun observeAll(): Flow<List<Paper>>

    /** Crée ou met à jour ; titre vide : ne fait rien et rend `null`. */
    suspend fun save(paper: Paper): Long?

    /** Réglé le [today] : un papier annuel passe à sa prochaine date, un papier ponctuel disparaît. */
    suspend fun markHandled(
        paper: Paper,
        today: LocalDate,
    )

    /** Remet un papier tel qu'il était (« Annuler »). */
    suspend fun restore(paper: Paper)

    suspend fun delete(id: Long)

    suspend fun deleteAll()
}

@Singleton
class RoomPaperRepository
    @Inject
    constructor(
        private val dao: PaperDao,
    ) : PaperRepository {
        override fun observeAll(): Flow<List<Paper>> =
            dao.observeAll().map { rows -> rows.map { Paper(it.id, it.title, it.dueOn, it.yearly, it.note) } }

        override suspend fun save(paper: Paper): Long? {
            val title = paper.title.trim().take(Paper.MAX_TITLE_LENGTH)
            if (title.isEmpty()) return null
            val note = paper.note.trim().take(Paper.MAX_NOTE_LENGTH)
            return dao.upsert(PaperEntity(paper.id, title, paper.dueOn, paper.yearly, note))
        }

        override suspend fun markHandled(
            paper: Paper,
            today: LocalDate,
        ) {
            val next = PaperMath.afterHandled(paper, today)
            if (next == null) dao.delete(paper.id) else restore(next)
        }

        override suspend fun restore(paper: Paper) {
            dao.upsert(PaperEntity(paper.id, paper.title, paper.dueOn, paper.yearly, paper.note))
        }

        override suspend fun delete(id: Long) = dao.delete(id)

        override suspend fun deleteAll() = dao.deleteAll()
    }

/** Papiers qu'on oublie souvent (`res/values/papers.xml`). */
interface PaperSuggestions {
    fun suggestions(): List<String>
}

@Singleton
class ResourcePaperSuggestions
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : PaperSuggestions {
        override fun suggestions(): List<String> = context.resources.getStringArray(R.array.papers_ideas).toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class PaperRepositoryModule {
    @Binds
    abstract fun bindPaperRepository(impl: RoomPaperRepository): PaperRepository

    @Binds
    abstract fun bindPaperSuggestions(impl: ResourcePaperSuggestions): PaperSuggestions
}
