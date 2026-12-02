package com.bastiensabos.betterhusband.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Nécessite `app/schemas/.../1.json` et `2.json` committés (générés par le build, jamais à la main). */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2KeepsThePartnerAndAddsDetailTables() {
        helper.createDatabase(DB_NAME, 1).apply {
            execSQL(
                "INSERT INTO partner (id, first_name, address_form, birthday, relationship_start) " +
                    "VALUES (1, 'Alex', 'NEUTRAL', '1990-05-17', NULL)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 2, true, MIGRATION_1_2)

        db.query("SELECT first_name FROM partner").use {
            assertThat(it.moveToFirst()).isTrue()
            assertThat(it.getString(0)).isEqualTo("Alex")
        }
        db.query("SELECT COUNT(*) FROM partner_taste").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(0)
        }
    }

    @Test
    fun migrate2To3AddsImportantDates() {
        helper.createDatabase(DB_NAME, 2).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 3, true, MIGRATION_2_3)

        db.execSQL("INSERT INTO important_date (title, kind, date, recurring) VALUES ('Mariage', 'ANNIVERSARY', '2015-06-20', 1)")
        db.query("SELECT COUNT(*) FROM important_date").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(1)
        }
    }

    @Test
    fun migrate3To4AddsIdeas() {
        helper.createDatabase(DB_NAME, 3).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 4, true, MIGRATION_3_4)

        db.execSQL("INSERT INTO idea (text, category, created_at, done) VALUES ('Pivoines', 'GIFT', 1800000000000, 0)")
        db.query("SELECT COUNT(*) FROM idea").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(1)
        }
    }

    @Test
    fun migrate4To5AddsHouseholdTasks() {
        helper.createDatabase(DB_NAME, 4).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 5, true, MIGRATION_4_5)

        db.execSQL(
            "INSERT INTO household_task (title, `repeat`, created_on, last_done_on) " +
                "VALUES ('Poubelles', 'WEEKLY', '2027-01-04', NULL)",
        )
        db.query("SELECT COUNT(*) FROM household_task").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(1)
        }
    }

    @Test
    fun migrate5To6AddsAttentionLog() {
        helper.createDatabase(DB_NAME, 5).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 6, true, MIGRATION_5_6)

        db.execSQL("INSERT INTO attention_log (date, attention_id, done) VALUES ('2027-01-20', 12, 0)")
        db.query("SELECT COUNT(*) FROM attention_log").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(1)
        }
    }

    @Test
    fun migrate6To7AddsCoupleProfile() {
        helper.createDatabase(DB_NAME, 6).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 7, true, MIGRATION_6_7)

        db.execSQL("INSERT INTO couple_profile (id, kids, interests) VALUES (1, 'YOUNG', 'SPORT')")
        db.query("SELECT kids, living FROM couple_profile").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("YOUNG")
            assertThat(it.isNull(1)).isTrue()
        }
    }

    @Test
    fun migrate7To8AddsFamilyToCoupleProfile() {
        helper.createDatabase(DB_NAME, 7).use {
            it.execSQL("INSERT INTO couple_profile (id, kids, interests) VALUES (1, 'YOUNG', 'SPORT')")
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 8, true, MIGRATION_7_8)

        db.query("SELECT kids, family FROM couple_profile").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("YOUNG")
            assertThat(it.getString(1)).isEmpty()
        }
    }

    @Test
    fun migrate8To9AddsSyncColumnsAndDuoTables() {
        helper.createDatabase(DB_NAME, 8).use {
            it.execSQL(
                "INSERT INTO household_task (title, `repeat`, created_on, last_done_on) " +
                    "VALUES ('Poubelles', 'WEEKLY', '2027-01-04', NULL), ('Linge', 'DAILY', '2027-01-04', NULL)",
            )
            it.execSQL(
                "INSERT INTO important_date (title, kind, date, recurring) VALUES ('Rencontre', 'ANNIVERSARY', '2019-06-01', 1)",
            )
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 9, true, MIGRATION_8_9)

        db.query("SELECT uid, shared, deleted FROM household_task").use {
            val uids = mutableSetOf<String>()
            while (it.moveToNext()) {
                uids += it.getString(0)
                assertThat(it.getInt(1)).isEqualTo(0)
                assertThat(it.getInt(2)).isEqualTo(0)
            }
            assertThat(uids).hasSize(2)
            assertThat(uids.all { uid -> UUID_V4.matches(uid) }).isTrue()
        }
        db.query("SELECT uid FROM important_date").use {
            it.moveToFirst()
            assertThat(UUID_V4.matches(it.getString(0))).isTrue()
        }
        db.execSQL("INSERT INTO wish (owner, text, created_at, uid) VALUES ('alex', 'Un carnet', 1, 'a')")
        db.execSQL("INSERT INTO duo_member (member_id, is_me) VALUES ('alex', 1)")
        db.execSQL("INSERT INTO duo_state (id, duo_id, last_seen, pushed_until, ended) VALUES (1, 'd', 0, 0, 0)")
    }

    @Test
    fun migrate9To10LinksIdeasToWishes() {
        helper.createDatabase(DB_NAME, 9).use {
            it.execSQL("INSERT INTO idea (text, category, created_at, done) VALUES ('Pivoines', 'GIFT', 1, 0)")
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 10, true, MIGRATION_9_10)

        db.query("SELECT text, wish_uid FROM idea").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Pivoines")
            assertThat(it.isNull(1)).isTrue()
        }
    }

    @Test
    fun migrate10To11AddsWhoDoesWhatToTasks() {
        helper.createDatabase(DB_NAME, 10).use {
            it.execSQL(
                "INSERT INTO household_task (title, `repeat`, created_on, last_done_on, uid) " +
                    "VALUES ('Poubelles', 'WEEKLY', '2027-01-04', '2027-01-10', 'u1')",
            )
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 11, true, MIGRATION_10_11)

        db.query("SELECT title, last_done_on, assignee, last_done_by FROM household_task").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Poubelles")
            assertThat(it.getString(1)).isEqualTo("2027-01-10")
            assertThat(it.isNull(2)).isTrue()
            assertThat(it.isNull(3)).isTrue()
        }
    }

    @Test
    fun migrate11To12AddsGiftTracking() {
        helper.createDatabase(DB_NAME, 11).use {
            it.execSQL("INSERT INTO idea (text, category, created_at, done) VALUES ('Pivoines', 'GIFT', 0, 0)")
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 12, true, MIGRATION_11_12)

        db.query("SELECT text, bought_at, hiding_place FROM idea").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Pivoines")
            assertThat(it.isNull(1)).isTrue()
            assertThat(it.isNull(2)).isTrue()
        }
    }

    @Test
    fun migrate12To13AddsTalkPreparations() {
        helper.createDatabase(DB_NAME, 12).use {
            it.execSQL("INSERT INTO idea (text, category, created_at, done) VALUES ('Pivoines', 'GIFT', 0, 0)")
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 13, true, MIGRATION_12_13)

        db.execSQL(
            "INSERT INTO talk_prep (topic, feeling, need, request, moment, created_at, done) " +
                "VALUES ('Les vacances', '', '', '', '', 0, 0)",
        )
        db.query("SELECT topic, done FROM talk_prep").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Les vacances")
            assertThat(it.getInt(1)).isEqualTo(0)
        }
        db.query("SELECT text FROM idea").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Pivoines")
        }
    }

    @Test
    fun migrate13To14AddsAttentionReaction() {
        helper.createDatabase(DB_NAME, 13).use {
            it.execSQL("INSERT INTO attention_log (date, attention_id, done) VALUES ('2027-01-20', 3, 1)")
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 14, true, MIGRATION_13_14)

        db.query("SELECT attention_id, done, reaction FROM attention_log").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(3)
            assertThat(it.getInt(1)).isEqualTo(1)
            assertThat(it.isNull(2)).isTrue()
        }
    }

    @Test
    fun migrate14To15AddsRituals() {
        helper.createDatabase(DB_NAME, 14).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 15, true, MIGRATION_14_15)

        db.execSQL("INSERT INTO ritual (title, rhythm, created_on, last_done_on) VALUES ('Un café ensemble', 'DAILY', '2027-01-20', NULL)")
        db.query("SELECT title, rhythm, last_done_on FROM ritual").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Un café ensemble")
            assertThat(it.getString(1)).isEqualTo("DAILY")
            assertThat(it.isNull(2)).isTrue()
        }
    }

    @Test
    fun migrate15To16AddsThingsToDoTogether() {
        helper.createDatabase(DB_NAME, 15).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 16, true, MIGRATION_15_16)

        db.execSQL("INSERT INTO together_item (text, created_on, done_on, memory) VALUES ('Voir la mer en hiver', '2027-01-20', NULL, '')")
        db.query("SELECT text, done_on, memory FROM together_item").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Voir la mer en hiver")
            assertThat(it.isNull(1)).isTrue()
            assertThat(it.getString(2)).isEmpty()
        }
    }

    @Test
    fun migrate16To17AddsPapers() {
        helper.createDatabase(DB_NAME, 16).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 17, true, MIGRATION_16_17)

        db.execSQL("INSERT INTO paper (title, due_on, yearly, note) VALUES ('Contrôle technique', '2027-03-01', 0, '')")
        db.query("SELECT title, due_on, yearly FROM paper").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("Contrôle technique")
            assertThat(it.getString(1)).isEqualTo("2027-03-01")
            assertThat(it.getInt(2)).isEqualTo(0)
        }
    }

    @Test
    fun migrate17To18AddsCareMode() {
        helper.createDatabase(DB_NAME, 17).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 18, true, MIGRATION_17_18)

        db.execSQL("INSERT INTO care_mode (id, started_on) VALUES (1, '2027-01-20')")
        db.query("SELECT started_on FROM care_mode WHERE id = 1").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("2027-01-20")
        }
    }

    @Test
    fun migrate18To19AddsLetters() {
        helper.createDatabase(DB_NAME, 18).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 19, true, MIGRATION_18_19)

        db.execSQL("INSERT INTO letter (body, written_on, open_on, opened_on) VALUES ('Pour plus tard', '2027-01-20', '2028-01-20', NULL)")
        db.query("SELECT open_on, opened_on FROM letter").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("2028-01-20")
            assertThat(it.isNull(1)).isTrue()
        }
    }

    @Test
    fun migrate19To20AddsPausePeriods() {
        helper.createDatabase(DB_NAME, 19).close()

        val db = helper.runMigrationsAndValidate(DB_NAME, 20, true, MIGRATION_19_20)

        db.execSQL("INSERT INTO pause_period (started_on, until) VALUES ('2027-01-20', '2027-01-26')")
        db.query("SELECT started_on, until FROM pause_period").use {
            it.moveToFirst()
            assertThat(it.getString(0)).isEqualTo("2027-01-20")
            assertThat(it.getString(1)).isEqualTo("2027-01-26")
        }
    }

    private companion object {
        val UUID_V4 = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
        const val DB_NAME = "migration-test"
    }
}
