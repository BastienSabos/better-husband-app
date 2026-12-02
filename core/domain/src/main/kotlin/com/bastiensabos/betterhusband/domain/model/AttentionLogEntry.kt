package com.bastiensabos.betterhusband.domain.model

import java.time.LocalDate

/**
 * L'attention proposée un jour donné. [attentionId] désigne une entrée de la banque d'attentions : les identifiants
 * sont stables (la banque ne fait que s'allonger), car l'historique les garde. [done] : l'utilisateur l'a faite.
 */
data class AttentionLogEntry(
    val date: LocalDate,
    val attentionId: Int,
    val done: Boolean = false,
    /** Comment l'attention a été reçue, d'après l'utilisateur ; `null` tant qu'il n'a rien dit. */
    val reaction: AttentionReaction? = null,
)

/** « Et de son côté ? » : le retour de l'utilisateur sur une attention faite. Le domaine ne porte aucun texte. */
enum class AttentionReaction {
    /** Ça a touché : l'idée reste dans le tirage habituel. */
    TOUCHED,

    /** Bof : l'idée ne revient pas avant longtemps. */
    MEH,

    /** Passé inaperçu : ça ne dit rien du goût de l'autre, l'idée reste dans le tirage habituel. */
    UNNOTICED,
}
