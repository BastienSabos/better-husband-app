package com.bastiensabos.betterhusband.domain.model

import java.time.LocalDate

/** Une pause de l'appli, du [startedOn] au [until] inclus : ni attention ni série à tenir pendant ces jours-là. */
data class PausePeriod(
    val id: Long = 0,
    val startedOn: LocalDate,
    val until: LocalDate,
)
