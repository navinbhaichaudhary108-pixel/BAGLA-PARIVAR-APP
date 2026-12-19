package com.example

import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.MISSING_VALUE_PLACEHOLDER
import com.example.domain.displayOrDash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DisplayPlaceholdersUnitTest {

    @Test
    fun displayOrDash_replacesAllMissingSentinelsWithTripleDash() {
        assertEquals("---", MISSING_VALUE_PLACEHOLDER)
        assertEquals("---", displayOrDash(null))
        assertEquals("---", displayOrDash(""))
        assertEquals("---", displayOrDash("   "))
        assertEquals("---", displayOrDash("UNKNOWN"))
        assertEquals("---", displayOrDash("unknown"))
        assertEquals("---", displayOrDash("N/A"))
        assertEquals("---", displayOrDash("n/a"))
        assertEquals("---", displayOrDash("Not Available"))
        assertEquals("---", displayOrDash("Not recorded"))
        assertEquals("---", displayOrDash("Not specified"))
        assertEquals("---", displayOrDash("ઉપલબ્ધ નથી"))
        assertEquals("---", displayOrDash("નોંધાયેલ નથી"))
        assertEquals("O+", displayOrDash("  O+  "))
        assertEquals("રાણેસરી", displayOrDash("રાણેસરી"))
    }

    @Test
    fun idCardHelpersAndCsv_useTripleDashForMissingFields() {
        val emptyMember = FamilyMember(
            id = "m1",
            fullName = "Test Member",
            gujaratiName = "ટેસ્ટ સભ્ય",
            bloodGroup = "UNKNOWN"
        )
        assertEquals("---", ContactAndExportHelpers.resolveIdCardCurrentLocation(emptyMember, AppLanguage.GUJARATI))
        assertEquals("---", ContactAndExportHelpers.resolveIdCardOccupation(emptyMember, AppLanguage.GUJARATI))
        val (permAddr, currAddr) = ContactAndExportHelpers.resolveIdCardAddresses(emptyMember, AppLanguage.GUJARATI)
        assertEquals("---", permAddr)
        assertEquals("---", currAddr)

        val csv = ContactAndExportHelpers.buildFamilyDirectoryCsv(listOf(emptyMember))
        assertFalse(csv.contains("\"UNKNOWN\""))
    }
}
