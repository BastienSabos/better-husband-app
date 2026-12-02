package com.bastiensabos.betterhusband.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v1 → v2 : goûts, tailles et proches de la fiche partenaire. La table `partner` ne change pas. */
val MIGRATION_1_2 =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `partner_taste` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`category` TEXT NOT NULL, `label` TEXT NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `partner_size` " +
                    "(`kind` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`kind`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `partner_relative` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`relation` TEXT NOT NULL, `name` TEXT NOT NULL, `birthday` TEXT)",
            )
        }
    }

/** v2 → v3 : dates qui comptent saisies par l'utilisateur. */
val MIGRATION_2_3 =
    object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `important_date` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
                    "`kind` TEXT NOT NULL, `date` TEXT NOT NULL, `recurring` INTEGER NOT NULL)",
            )
        }
    }

/** v3 → v4 : carnet d'idées. */
val MIGRATION_3_4 =
    object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `idea` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, " +
                    "`category` TEXT NOT NULL, `created_at` INTEGER NOT NULL, `done` INTEGER NOT NULL)",
            )
        }
    }

/** v4 → v5 : tâches récurrentes du foyer. */
val MIGRATION_4_5 =
    object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `household_task` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
                    "`repeat` TEXT NOT NULL, `created_on` TEXT NOT NULL, `last_done_on` TEXT)",
            )
        }
    }

/** v5 → v6 : historique des attentions du jour (une ligne par jour). */
val MIGRATION_5_6 =
    object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `attention_log` " +
                    "(`date` TEXT NOT NULL, `attention_id` INTEGER NOT NULL, `done` INTEGER NOT NULL, PRIMARY KEY(`date`))",
            )
        }
    }

/** v6 → v7 : profil du couple (enfants, vie commune, budget, rythme, centres d'intérêt), pour filtrer les attentions. */
val MIGRATION_6_7 =
    object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `couple_profile` " +
                    "(`id` INTEGER NOT NULL, `kids` TEXT, `living` TEXT, `budget` TEXT, `rhythm` TEXT, " +
                    "`interests` TEXT NOT NULL, PRIMARY KEY(`id`))",
            )
        }
    }

/** v7 → v8 : situation familiale du profil (famille recomposée, garde alternée), pour des attentions qui s'y prêtent. */
val MIGRATION_7_8 =
    object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `couple_profile` ADD COLUMN `family` TEXT NOT NULL DEFAULT ''")
        }
    }

/**
 * v8 → v9 : mode duo (ADR 0004, `docs/duo.md`). Les tâches et les dates gagnent un identifiant stable et les colonnes
 * de synchro (tout reste privé : `shared` = 0) ; trois tables nouvelles : envies, membres du duo, état de la synchro.
 */
val MIGRATION_8_9 =
    object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            for (table in listOf("household_task", "important_date")) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `uid` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `shared` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `revision` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `author` TEXT")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `deleted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `local_changed_at` INTEGER NOT NULL DEFAULT 0")
                // Un UUID version 4 par ligne existante (randomblob est évalué pour chaque ligne).
                db.execSQL("UPDATE `$table` SET `uid` = $UUID_V4_SQL")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_uid` ON `$table` (`uid`)")
            }
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `wish` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `owner` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                    "`link` TEXT, `created_at` INTEGER NOT NULL, `uid` TEXT NOT NULL DEFAULT '', " +
                    "`shared` INTEGER NOT NULL DEFAULT 0, `revision` INTEGER NOT NULL DEFAULT 0, `author` TEXT, " +
                    "`deleted` INTEGER NOT NULL DEFAULT 0, `local_changed_at` INTEGER NOT NULL DEFAULT 0)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_wish_uid` ON `wish` (`uid`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `duo_member` " +
                    "(`member_id` TEXT NOT NULL, `is_me` INTEGER NOT NULL, PRIMARY KEY(`member_id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `duo_state` " +
                    "(`id` INTEGER NOT NULL, `duo_id` TEXT NOT NULL, `last_seen` INTEGER NOT NULL, " +
                    "`pushed_until` INTEGER NOT NULL, `ended` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
        }
    }

/** v10 : une idée peut répondre à une envie de l'autre (« Je m'en occupe »). */
val MIGRATION_9_10 =
    object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `idea` ADD COLUMN `wish_uid` TEXT")
        }
    }

/** v11 : qui s'occupe d'une tâche du foyer, et qui l'a faite en dernier (mode duo). */
val MIGRATION_10_11 =
    object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `household_task` ADD COLUMN `assignee` TEXT")
            db.execSQL("ALTER TABLE `household_task` ADD COLUMN `last_done_by` TEXT")
        }
    }

/** v12 : suivi d'un cadeau, de l'achat à la cachette (catalogue 2026-12-02). */
val MIGRATION_11_12 =
    object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `idea` ADD COLUMN `bought_at` INTEGER")
            db.execSQL("ALTER TABLE `idea` ADD COLUMN `hiding_place` TEXT")
        }
    }

/** v13 : discussions préparées à l'avance (catalogue 2026-12-02), privées, sans synchro. */
val MIGRATION_12_13 =
    object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `talk_prep` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `topic` TEXT NOT NULL, `feeling` TEXT NOT NULL, " +
                    "`need` TEXT NOT NULL, `request` TEXT NOT NULL, `moment` TEXT NOT NULL, " +
                    "`created_at` INTEGER NOT NULL, `done` INTEGER NOT NULL)",
            )
        }
    }

/** v14 : « Et de son côté ? », le retour sur une attention faite (catalogue 2026-12-02). */
val MIGRATION_13_14 =
    object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `attention_log` ADD COLUMN `reaction` TEXT")
        }
    }

/** v15 : les rituels du couple (catalogue 2026-12-02), locaux, sans synchro. */
val MIGRATION_14_15 =
    object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `ritual` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `rhythm` TEXT NOT NULL, " +
                    "`created_on` TEXT NOT NULL, `last_done_on` TEXT)",
            )
        }
    }

/** v16 : les choses à faire ensemble (catalogue 2026-12-02), locales, sans synchro. */
val MIGRATION_15_16 =
    object : Migration(15, 16) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `together_item` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, `created_on` TEXT NOT NULL, " +
                    "`done_on` TEXT, `memory` TEXT NOT NULL)",
            )
        }
    }

/** v17 : les papiers et échéances du foyer (catalogue 2026-12-02), locaux, sans synchro. */
val MIGRATION_16_17 =
    object : Migration(16, 17) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `paper` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `due_on` TEXT NOT NULL, " +
                    "`yearly` INTEGER NOT NULL, `note` TEXT NOT NULL)",
            )
        }
    }

/** v18 : le mode « quand l'autre est malade », une seule ligne avec le jour de début, sans détail de santé. */
val MIGRATION_17_18 =
    object : Migration(17, 18) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `care_mode` (`id` INTEGER PRIMARY KEY NOT NULL, `started_on` TEXT NOT NULL)",
            )
        }
    }

/** v19 : les lettres pour plus tard, locales, jamais synchronisées. */
val MIGRATION_18_19 =
    object : Migration(18, 19) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `letter` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `body` TEXT NOT NULL, `written_on` TEXT NOT NULL, " +
                    "`open_on` TEXT NOT NULL, `opened_on` TEXT)",
            )
        }
    }

/** v20 : les périodes du mode pause, locales, pour que la série enjambe ces jours-là. */
val MIGRATION_19_20 =
    object : Migration(19, 20) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `pause_period` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `started_on` TEXT NOT NULL, `until` TEXT NOT NULL)",
            )
        }
    }

private const val UUID_V4_SQL =
    "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' || " +
        "substr('89ab', abs(random()) % 4 + 1, 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"
