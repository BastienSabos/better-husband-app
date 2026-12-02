package com.bastiensabos.betterhusband.domain

import kotlin.random.Random

/** Thèmes des questions pour se découvrir, du plus léger au plus intime. */
enum class QuestionTheme {
    LIGHT,
    MEMORIES,
    FUTURE,
    DEEP,
    US,
}

/**
 * Un paquet mélangé une fois pour toutes par [seed] : on parcourt les questions dans cet ordre, sans en revoir une
 * avant d'avoir fait le tour. Le même [seed] redonne le même ordre (rotation de l'écran, mort du processus).
 */
object QuestionDeck {
    fun order(
        size: Int,
        seed: Long,
    ): List<Int> = (0 until size).shuffled(Random(seed))

    /** La question à la position [position], qui reboucle au début une fois le paquet fini. */
    fun indexAt(
        size: Int,
        seed: Long,
        position: Int,
    ): Int? {
        if (size <= 0) return null
        return order(size, seed)[Math.floorMod(position, size)]
    }
}
