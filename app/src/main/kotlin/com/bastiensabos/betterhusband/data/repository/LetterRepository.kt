package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.local.dao.LetterDao
import com.bastiensabos.betterhusband.data.local.entity.LetterEntity
import com.bastiensabos.betterhusband.domain.LetterMath
import com.bastiensabos.betterhusband.domain.model.Letter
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

/** Les lettres pour plus tard, gardées sur ce téléphone et jamais envoyées par l'appli. */
interface LetterRepository {
    fun observeAll(): Flow<List<Letter>>

    /**
     * Scelle une nouvelle lettre. Texte vide ou date d'ouverture qui n'est pas dans le futur : ne fait rien et rend
     * `null`.
     */
    suspend fun add(
        body: String,
        writtenOn: LocalDate,
        openOn: LocalDate,
    ): Long?

    suspend fun markOpened(
        id: Long,
        date: LocalDate,
    )

    /** Remet une lettre telle qu'elle était (« Annuler »). */
    suspend fun restore(letter: Letter)

    suspend fun delete(id: Long)

    suspend fun deleteAll()
}

@Singleton
class RoomLetterRepository
    @Inject
    constructor(
        private val dao: LetterDao,
    ) : LetterRepository {
        override fun observeAll(): Flow<List<Letter>> =
            dao.observeAll().map { rows -> rows.map { Letter(it.id, it.body, it.writtenOn, it.openOn, it.openedOn) } }

        override suspend fun add(
            body: String,
            writtenOn: LocalDate,
            openOn: LocalDate,
        ): Long? {
            val text = body.trim().take(Letter.MAX_BODY_LENGTH)
            if (text.isEmpty() || !LetterMath.isValidOpenOn(openOn, writtenOn)) return null
            return dao.upsert(LetterEntity(body = text, writtenOn = writtenOn, openOn = openOn, openedOn = null))
        }

        override suspend fun markOpened(
            id: Long,
            date: LocalDate,
        ) = dao.markOpened(id, date)

        override suspend fun restore(letter: Letter) {
            dao.upsert(LetterEntity(letter.id, letter.body, letter.writtenOn, letter.openOn, letter.openedOn))
        }

        override suspend fun delete(id: Long) = dao.delete(id)

        override suspend fun deleteAll() = dao.deleteAll()
    }

/** Pistes pour commencer une lettre (`res/values/letters.xml`). */
interface LetterPrompts {
    fun all(): List<String>
}

@Singleton
class ResourceLetterPrompts
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LetterPrompts {
        override fun all(): List<String> = context.resources.getStringArray(R.array.letter_prompts).toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class LetterRepositoryModule {
    @Binds
    abstract fun bindLetterRepository(impl: RoomLetterRepository): LetterRepository

    @Binds
    abstract fun bindLetterPrompts(impl: ResourceLetterPrompts): LetterPrompts
}
