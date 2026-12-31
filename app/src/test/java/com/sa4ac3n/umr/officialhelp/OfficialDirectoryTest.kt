package com.sa4ac3n.umr.officialhelp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficialDirectoryTest {
    @Test
    fun everyAgencyHasVerificationDateAndHttpsUrl() {
        assertTrue(officialAgencies.isNotEmpty())
        officialAgencies.forEach { agency ->
            assertTrue("Missing verified date for ${agency.id}", agency.verifiedDate.isNotBlank())
            assertTrue("Non-HTTPS official URL for ${agency.id}", agency.officialUrl.startsWith("https://"))
            assertTrue("Non-HTTPS source URL for ${agency.id}", agency.sourceUrl.startsWith("https://"))
        }
    }

    @Test
    fun answeringTheQuestionersContainsVerifiedNumbers() {
        val prh = officialAgencies.first { it.id == "prh_answering" }
        assertEquals(listOf("8001222100", "8001222400", "8001111935"), prh.phones.map { it.number })
        assertTrue(prh.phones.all { it.isTollFreeKsa })
    }

    @Test
    fun filtersByCategoryAndPhoneNumber() {
        val byCat = filterOfficialAgencies(
            agencies = officialAgencies,
            category = AgencyCategory.TRANSPORT,
            query = ""
        ) { it.id }
        assertEquals(listOf("hhr"), byCat.map { it.id })

        val byPhone = filterOfficialAgencies(
            agencies = officialAgencies,
            category = AgencyCategory.ALL,
            query = "8001222100"
        ) { it.id }
        assertEquals(listOf("prh_answering"), byPhone.map { it.id })
    }
}
