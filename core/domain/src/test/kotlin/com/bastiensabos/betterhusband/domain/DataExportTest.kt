package com.bastiensabos.betterhusband.domain

import com.bastiensabos.betterhusband.domain.model.AddressForm
import com.bastiensabos.betterhusband.domain.model.AttentionLogEntry
import com.bastiensabos.betterhusband.domain.model.AttentionReaction
import com.bastiensabos.betterhusband.domain.model.CoupleProfile
import com.bastiensabos.betterhusband.domain.model.DateKind
import com.bastiensabos.betterhusband.domain.model.HouseholdTask
import com.bastiensabos.betterhusband.domain.model.Idea
import com.bastiensabos.betterhusband.domain.model.IdeaCategory
import com.bastiensabos.betterhusband.domain.model.ImportantDate
import com.bastiensabos.betterhusband.domain.model.Interest
import com.bastiensabos.betterhusband.domain.model.KidsAtHome
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.domain.model.Partner
import com.bastiensabos.betterhusband.domain.model.Relative
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.bastiensabos.betterhusband.domain.model.SizeKind
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import com.bastiensabos.betterhusband.domain.model.TaskRepeat
import com.bastiensabos.betterhusband.domain.model.Taste
import com.bastiensabos.betterhusband.domain.model.TasteCategory
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DataExportTest {
    private val exportedAt = Instant.parse("2027-01-20T10:00:00Z")

    private fun snapshot(
        partner: Partner? = null,
        ideas: List<Idea> = emptyList(),
    ) = UserDataSnapshot(
        partner = partner,
        dates = emptyList(),
        ideas = ideas,
        tasks = emptyList(),
        attentions = emptyList(),
        exportedAt = exportedAt,
    )

    @Test
    fun `empty snapshot gives empty lists and a null partner`() {
        val json = DataExport.toJson(snapshot())

        assertThat(json).contains("\"formatVersion\": 1")
        assertThat(json).contains("\"exportedAt\": \"2027-01-20T10:00:00Z\"")
        assertThat(json).contains("\"partner\": null")
        assertThat(json).contains("\"ideas\": []")
        assertThat(json).contains("\"attentions\": []")
        assertThat(json).contains("\"rituals\": []")
        assertThat(json).contains("\"together\": []")
        assertThat(json).contains("\"papers\": []")
        assertThat(json).contains("\"careModeSince\": null")
        assertThat(json).contains("\"letters\": []")
        assertThat(json).contains("\"pauses\": []")
    }

    @Test
    fun `partner profile is exported with tastes sizes and relatives`() {
        val partner =
            Partner(
                firstName = "Camille",
                addressForm = AddressForm.NEUTRAL,
                birthday = LocalDate.of(1990, 5, 17),
                tastes = listOf(Taste(TasteCategory.FLOWERS, "pivoines")),
                sizes = mapOf(SizeKind.SHOES to "40"),
                relatives = listOf(Relative("Alex", "ami")),
            )

        val json = DataExport.toJson(snapshot(partner = partner))

        assertThat(json).contains("\"firstName\": \"Camille\"")
        assertThat(json).contains("\"addressForm\": \"NEUTRAL\"")
        assertThat(json).contains("\"birthday\": \"1990-05-17\"")
        assertThat(json).contains("\"relationshipStart\": null")
        assertThat(json).contains("\"category\": \"FLOWERS\"")
        assertThat(json).contains("\"SHOES\": \"40\"")
        assertThat(json).contains("\"relation\": \"ami\"")
    }

    @Test
    fun `quotes backslashes and line breaks are escaped`() {
        val idea = Idea(text = "Un \"mot\" \\ doux\nligne\ttab\u0001", category = IdeaCategory.GIFT, createdAt = exportedAt)

        val json = DataExport.toJson(snapshot(ideas = listOf(idea)))

        assertThat(json).contains("\"text\": \"Un \\\"mot\\\" \\\\ doux\\nligne\\ttab\\u0001\"")
    }

    @Test
    fun `accents and emoji stay readable`() {
        val idea = Idea(text = "Café à Noël 🎁", category = IdeaCategory.OUTING, createdAt = exportedAt, done = true)

        val json = DataExport.toJson(snapshot(ideas = listOf(idea)))

        assertThat(json).contains("\"text\": \"Café à Noël 🎁\"")
        assertThat(json).contains("\"done\": true")
    }

    @Test
    fun `a gift keeps when it was bought and where it is hidden`() {
        val idea =
            Idea(
                text = "Montre",
                category = IdeaCategory.GIFT,
                createdAt = exportedAt,
                boughtAt = exportedAt,
                hidingPlace = "Armoire du haut",
            )

        val json = DataExport.toJson(snapshot(ideas = listOf(idea)))

        assertThat(json).contains("\"boughtAt\": \"$exportedAt\"")
        assertThat(json).contains("\"hidingPlace\": \"Armoire du haut\"")
    }

    @Test
    fun `talk preparations are exported with every answer`() {
        val talk =
            TalkPrep(
                topic = "Les vacances",
                feeling = "De la fatigue",
                need = "Du repos",
                request = "Une semaine sans visite",
                moment = "Dimanche matin",
                createdAt = exportedAt,
            )

        val json = DataExport.toJson(snapshot().copy(talks = listOf(talk)))

        assertThat(json).contains("\"talkPreparations\": [")
        assertThat(json).contains("\"request\": \"Une semaine sans visite\"")
        assertThat(json).contains("\"moment\": \"Dimanche matin\"")
    }

    @Test
    fun `rituals are exported with their rhythm and last time done`() {
        val ritual =
            Ritual(
                title = "Un café ensemble",
                rhythm = RitualRhythm.WEEKLY,
                createdOn = LocalDate.of(2027, 1, 4),
                lastDoneOn = LocalDate.of(2027, 1, 18),
            )

        val json = DataExport.toJson(snapshot().copy(rituals = listOf(ritual)))

        assertThat(json).contains("\"rituals\": [")
        assertThat(json).contains("\"title\": \"Un café ensemble\"")
        assertThat(json).contains("\"rhythm\": \"WEEKLY\"")
        assertThat(json).contains("\"lastDoneOn\": \"2027-01-18\"")
    }

    @Test
    fun `things done together keep their date and memory`() {
        val item =
            TogetherItem(
                text = "Faire du kayak",
                createdOn = LocalDate.of(2027, 1, 4),
                doneOn = LocalDate.of(2027, 1, 18),
                memory = "On a chaviré.",
            )

        val json = DataExport.toJson(snapshot().copy(together = listOf(item)))

        assertThat(json).contains("\"together\": [")
        assertThat(json).contains("\"doneOn\": \"2027-01-18\"")
        assertThat(json).contains("\"memory\": \"On a chaviré.\"")
    }

    @Test
    fun `papers keep their deadline, rhythm and note`() {
        val paper = Paper(title = "Assurance habitation", dueOn = LocalDate.of(2027, 2, 28), yearly = true, note = "Comparer avant")

        val json = DataExport.toJson(snapshot().copy(papers = listOf(paper)))

        assertThat(json).contains("\"papers\": [")
        assertThat(json).contains("\"dueOn\": \"2027-02-28\"")
        assertThat(json).contains("\"yearly\": true")
        assertThat(json).contains("\"note\": \"Comparer avant\"")
    }

    @Test
    fun `a letter keeps its text, even while sealed, and its dates`() {
        val letter = Letter(body = "Pour nos dix ans", writtenOn = LocalDate.of(2027, 1, 20), openOn = LocalDate.of(2028, 1, 20))

        val json = DataExport.toJson(snapshot().copy(letters = listOf(letter)))

        assertThat(json).contains("\"body\": \"Pour nos dix ans\"")
        assertThat(json).contains("\"openOn\": \"2028-01-20\"")
        assertThat(json).contains("\"openedOn\": null")
    }

    @Test
    fun `care mode exports only the day it started`() {
        val json = DataExport.toJson(snapshot().copy(careModeSince = LocalDate.of(2027, 1, 18)))

        assertThat(json).contains("\"careModeSince\": \"2027-01-18\"")
    }

    @Test
    fun `dates tasks and attentions are exported`() {
        val data =
            UserDataSnapshot(
                partner = null,
                dates = listOf(ImportantDate(title = "Voyage", kind = DateKind.OTHER, date = LocalDate.of(2027, 8, 1), recurring = false)),
                ideas = emptyList(),
                tasks = listOf(HouseholdTask(title = "Courses", repeat = TaskRepeat.WEEKLY, createdOn = LocalDate.of(2027, 1, 4))),
                attentions =
                    listOf(
                        AttentionLogEntry(LocalDate.of(2027, 1, 19), attentionId = 12, done = true, reaction = AttentionReaction.MEH),
                    ),
                exportedAt = exportedAt,
            )

        val json = DataExport.toJson(data)

        assertThat(json).contains("\"title\": \"Voyage\"")
        assertThat(json).contains("\"recurring\": false")
        assertThat(json).contains("\"repeat\": \"WEEKLY\"")
        assertThat(json).contains("\"lastDoneOn\": null")
        assertThat(json).contains("\"attentionId\": 12")
        assertThat(json).contains("\"reaction\": \"MEH\"")
    }

    @Test
    fun `export is indented and ends with a newline`() {
        val json = DataExport.toJson(snapshot())

        assertThat(json).startsWith("{\n  \"formatVersion\"")
        assertThat(json).endsWith("}\n")
    }

    @Test
    fun `couple profile is exported, unanswered questions as null`() {
        val profile = CoupleProfile(kids = KidsAtHome.YOUNG, interests = setOf(Interest.SPORT, Interest.CULTURE))

        val json = DataExport.toJson(snapshot().copy(coupleProfile = profile))

        assertThat(json).contains("\"kids\": \"YOUNG\"")
        assertThat(json).contains("\"living\": null")
        assertThat(json).contains("\"CULTURE\",\n      \"SPORT\"")
        assertThat(json).contains("\"family\": []")
    }
}
