package com.bastiensabos.betterhusband.domain

/** Comment on joint une ligne d'aide : un appel, ou un SMS quand on ne peut pas parler. */
enum class HelpChannel { CALL, SMS }

/**
 * Lignes d'écoute et d'urgence vers lesquelles l'app oriente (principe 6 : coach, pas thérapeute).
 * Numéros valables en France, vérifiés le 2026-12-02 sur les sites publics (info.gouv.fr, sante.fr, associations).
 * À revérifier chaque année avant une version : un numéro faux sur cette page est le pire bug possible.
 */
enum class HelpLine(
    val number: String,
    val channel: HelpChannel = HelpChannel.CALL,
) {
    POLICE("17"),
    SAMU("15"),
    EUROPEAN_EMERGENCY("112"),
    EMERGENCY_SMS("114", HelpChannel.SMS),
    DOMESTIC_VIOLENCE("3919"),
    VICTIM_SUPPORT("116 006"),
    VIOLENCE_AUTHORS("08 019 019 11"),
    SUICIDE_PREVENTION("3114"),
    SOS_AMITIE("09 72 39 40 50"),
    PARENTS_BABY("0 800 00 34 56"),
    PARENTS_IN_CRISIS("0 805 382 300"),
    CHILD_IN_DANGER("119"),
    ;

    /** Le numéro chiffre par chiffre, pour que TalkBack ne lise pas « trois mille neuf cent dix-neuf ». */
    val spokenNumber: String
        get() = number.filter(Char::isDigit).toList().joinToString(" ")

    /** L'adresse que comprend le composeur ou la messagerie : chiffres seuls, sans espaces. */
    val uri: String
        get() {
            val digits = number.filter(Char::isDigit)
            return when (channel) {
                HelpChannel.CALL -> "tel:$digits"
                HelpChannel.SMS -> "smsto:$digits"
            }
        }
}

/** Les rubriques de la page « Trouver de l'aide », de la plus urgente à la moins urgente. */
enum class HelpTopic(
    val lines: List<HelpLine>,
) {
    EMERGENCY(listOf(HelpLine.POLICE, HelpLine.SAMU, HelpLine.EUROPEAN_EMERGENCY, HelpLine.EMERGENCY_SMS)),
    VIOLENCE(listOf(HelpLine.DOMESTIC_VIOLENCE, HelpLine.VICTIM_SUPPORT, HelpLine.VIOLENCE_AUTHORS)),
    DISTRESS(listOf(HelpLine.SUICIDE_PREVENTION, HelpLine.SOS_AMITIE)),
    PARENTS(listOf(HelpLine.PARENTS_BABY, HelpLine.PARENTS_IN_CRISIS, HelpLine.CHILD_IN_DANGER)),

    /** Pas de numéro national : la rubrique oriente vers le conseil conjugal et la médiation familiale. */
    COUPLE(emptyList()),
}
