package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/** Gestes de réparation après une dispute (`res/values/repair.xml`). Rien n'est stocké. */
interface RepairGestureBank {
    fun gestures(): List<String>
}

@Singleton
class ResourceRepairGestureBank
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : RepairGestureBank {
        override fun gestures(): List<String> = context.resources.getStringArray(R.array.repair_gestures).toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class RepairGestureBankModule {
    @Binds
    abstract fun bindRepairGestureBank(impl: ResourceRepairGestureBank): RepairGestureBank
}
