package com.bastiensabos.betterhusband.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HelpLinesTest {
    @Test
    fun `a call keeps only the digits of the displayed number`() {
        assertThat(HelpLine.SOS_AMITIE.uri).isEqualTo("tel:0972394050")
        assertThat(HelpLine.VICTIM_SUPPORT.uri).isEqualTo("tel:116006")
    }

    @Test
    fun `the emergency text line opens the messaging app`() {
        assertThat(HelpLine.EMERGENCY_SMS.uri).isEqualTo("smsto:114")
    }

    @Test
    fun `a screen reader spells the number digit by digit`() {
        assertThat(HelpLine.DOMESTIC_VIOLENCE.spokenNumber).isEqualTo("3 9 1 9")
    }

    @Test
    fun `emergencies come first`() {
        assertThat(HelpTopic.entries.first()).isEqualTo(HelpTopic.EMERGENCY)
        assertThat(HelpTopic.EMERGENCY.lines).contains(HelpLine.POLICE)
    }

    @Test
    fun `every line appears in exactly one topic`() {
        val listed = HelpTopic.entries.flatMap { it.lines }
        assertThat(listed).containsExactlyElementsIn(HelpLine.entries)
    }
}
