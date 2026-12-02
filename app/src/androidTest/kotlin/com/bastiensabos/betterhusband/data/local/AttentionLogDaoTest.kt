package com.bastiensabos.betterhusband.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.data.local.entity.AttentionLogEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Le SQL réel de `setDone` et `setReaction` : les faux des tests unitaires ne font que le recopier. */
@RunWith(AndroidJUnit4::class)
class AttentionLogDaoTest {
    private lateinit var database: AppDatabase
    private val day = LocalDate.of(2027, 1, 20)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun reaction() =
        database
            .attentionLogDao()
            .observeAll()
            .first()
            .single()
            .reaction

    @Test
    fun reactionIsIgnoredUntilTheAttentionIsDone() =
        runBlocking {
            val dao = database.attentionLogDao()
            dao.upsert(AttentionLogEntity(day, attentionId = 3, done = false))

            dao.setReaction(day, "TOUCHED")

            assertThat(reaction()).isNull()
        }

    @Test
    fun reactionIsKeptOnADoneAttentionAndClearedWhenUnchecked() =
        runBlocking {
            val dao = database.attentionLogDao()
            dao.upsert(AttentionLogEntity(day, attentionId = 3, done = false))
            dao.setDone(day, true)

            dao.setReaction(day, "MEH")
            assertThat(reaction()).isEqualTo("MEH")
            dao.setDone(day, true)
            assertThat(reaction()).isEqualTo("MEH")

            dao.setDone(day, false)
            assertThat(reaction()).isNull()
        }
}
