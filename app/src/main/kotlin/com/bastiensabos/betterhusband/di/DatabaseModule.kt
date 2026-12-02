package com.bastiensabos.betterhusband.di

import android.content.Context
import androidx.room.Room
import com.bastiensabos.betterhusband.data.local.AppDatabase
import com.bastiensabos.betterhusband.data.local.DatabaseKeyProvider
import com.bastiensabos.betterhusband.data.local.KeystoreDatabaseKeyProvider
import com.bastiensabos.betterhusband.data.local.MIGRATION_10_11
import com.bastiensabos.betterhusband.data.local.MIGRATION_11_12
import com.bastiensabos.betterhusband.data.local.MIGRATION_12_13
import com.bastiensabos.betterhusband.data.local.MIGRATION_13_14
import com.bastiensabos.betterhusband.data.local.MIGRATION_14_15
import com.bastiensabos.betterhusband.data.local.MIGRATION_15_16
import com.bastiensabos.betterhusband.data.local.MIGRATION_16_17
import com.bastiensabos.betterhusband.data.local.MIGRATION_17_18
import com.bastiensabos.betterhusband.data.local.MIGRATION_18_19
import com.bastiensabos.betterhusband.data.local.MIGRATION_19_20
import com.bastiensabos.betterhusband.data.local.MIGRATION_1_2
import com.bastiensabos.betterhusband.data.local.MIGRATION_2_3
import com.bastiensabos.betterhusband.data.local.MIGRATION_3_4
import com.bastiensabos.betterhusband.data.local.MIGRATION_4_5
import com.bastiensabos.betterhusband.data.local.MIGRATION_5_6
import com.bastiensabos.betterhusband.data.local.MIGRATION_6_7
import com.bastiensabos.betterhusband.data.local.MIGRATION_7_8
import com.bastiensabos.betterhusband.data.local.MIGRATION_8_9
import com.bastiensabos.betterhusband.data.local.MIGRATION_9_10
import com.bastiensabos.betterhusband.data.local.dao.AttentionLogDao
import com.bastiensabos.betterhusband.data.local.dao.CareModeDao
import com.bastiensabos.betterhusband.data.local.dao.CoupleProfileDao
import com.bastiensabos.betterhusband.data.local.dao.DuoDao
import com.bastiensabos.betterhusband.data.local.dao.HouseholdTaskDao
import com.bastiensabos.betterhusband.data.local.dao.IdeaDao
import com.bastiensabos.betterhusband.data.local.dao.ImportantDateDao
import com.bastiensabos.betterhusband.data.local.dao.LetterDao
import com.bastiensabos.betterhusband.data.local.dao.PaperDao
import com.bastiensabos.betterhusband.data.local.dao.PartnerDao
import com.bastiensabos.betterhusband.data.local.dao.PausePeriodDao
import com.bastiensabos.betterhusband.data.local.dao.RitualDao
import com.bastiensabos.betterhusband.data.local.dao.TalkPrepDao
import com.bastiensabos.betterhusband.data.local.dao.TogetherItemDao
import com.bastiensabos.betterhusband.data.local.dao.WishDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseBindingsModule {
    @Binds
    abstract fun bindKeyProvider(impl: KeystoreDatabaseKeyProvider): DatabaseKeyProvider
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        keyProvider: DatabaseKeyProvider,
    ): AppDatabase {
        System.loadLibrary("sqlcipher")
        return Room
            .databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .openHelperFactory(SupportOpenHelperFactory(keyProvider.passphrase()))
            // Jamais de migration destructive : on ne perd pas les souvenirs d'un couple.
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17,
                MIGRATION_17_18,
                MIGRATION_18_19,
                MIGRATION_19_20,
            ).build()
    }

    @Provides
    fun providePartnerDao(database: AppDatabase): PartnerDao = database.partnerDao()

    @Provides
    fun provideImportantDateDao(database: AppDatabase): ImportantDateDao = database.importantDateDao()

    @Provides
    fun provideIdeaDao(database: AppDatabase): IdeaDao = database.ideaDao()

    @Provides
    fun provideHouseholdTaskDao(database: AppDatabase): HouseholdTaskDao = database.householdTaskDao()

    @Provides
    fun provideWishDao(database: AppDatabase): WishDao = database.wishDao()

    @Provides
    fun provideDuoDao(database: AppDatabase): DuoDao = database.duoDao()

    @Provides
    fun provideAttentionLogDao(database: AppDatabase): AttentionLogDao = database.attentionLogDao()

    @Provides
    fun provideCoupleProfileDao(database: AppDatabase): CoupleProfileDao = database.coupleProfileDao()

    @Provides
    fun provideTalkPrepDao(database: AppDatabase): TalkPrepDao = database.talkPrepDao()

    @Provides
    fun provideRitualDao(database: AppDatabase): RitualDao = database.ritualDao()

    @Provides
    fun provideTogetherItemDao(database: AppDatabase): TogetherItemDao = database.togetherItemDao()

    @Provides
    fun providePaperDao(database: AppDatabase): PaperDao = database.paperDao()

    @Provides
    fun provideCareModeDao(database: AppDatabase): CareModeDao = database.careModeDao()

    @Provides
    fun provideLetterDao(database: AppDatabase): LetterDao = database.letterDao()

    @Provides
    fun providePausePeriodDao(database: AppDatabase): PausePeriodDao = database.pausePeriodDao()
}
