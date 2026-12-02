package com.bastiensabos.betterhusband.data.repository

import com.bastiensabos.betterhusband.domain.CareMath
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

    override suspend fun clearIfExpired(today: LocalDate) {
        val since = state.value ?: return
        if (!CareMath.isActive(since, today)) state.value = null
    }
}

class FakeCareGestures(
    private val gestures: List<String> = listOf("Une soupe maison", "Un plaid et sa série", "Les courses faites"),
) : CareGestures {
    override fun all(): List<String> = gestures
}
