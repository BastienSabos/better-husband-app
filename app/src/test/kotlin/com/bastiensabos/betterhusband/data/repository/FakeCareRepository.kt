package com.bastiensabos.betterhusband.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeCareRepository(
    initial: LocalDate? = null,
) : CareRepository {
    val state = MutableStateFlow(initial)

    override fun observeSince(): Flow<LocalDate?> = state

    override suspend fun start(date: LocalDate) {
        state.value = date
    }

    override suspend fun stop() {
        state.value = null
    }
}

class FakeCareGestures(
    private val gestures: List<String> = listOf("Une soupe maison", "Un plaid et sa série", "Les courses faites"),
) : CareGestures {
    override fun all(): List<String> = gestures
}
