package com.sa4ac3n.umr.officialhelp

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R

enum class AgencyCategory(@StringRes val labelRes: Int) {
    ALL(R.string.cat_all),
    RELIGIOUS_GUIDANCE(R.string.agency_cat_religious),
    HAJJ_UMRAH(R.string.agency_cat_hajj),
    HARAMAIN_SERVICES(R.string.agency_cat_haramain),
    HEALTH_EMERGENCY(R.string.agency_cat_health),
    TRANSPORT(R.string.agency_cat_transport)
}

data class AgencyPhone(
    val number: String,
    val isTollFreeKsa: Boolean
)

data class OfficialAgency(
    val id: String,
    val category: AgencyCategory,
    @StringRes val nameRes: Int,
    @StringRes val summaryRes: Int,
    @StringRes val servicesRes: Int,
    val phones: List<AgencyPhone>,
    val officialUrl: String,
    val sourceUrl: String,
    val verifiedDate: String
)

const val DIRECTORY_VERIFIED_DATE = "2026-12-31"

/** Verified official agencies documented in docs/REQUIREMENTS.md section 3.9. */
val officialAgencies: List<OfficialAgency> = listOf(
    OfficialAgency(
        id = "prh_answering",
        category = AgencyCategory.RELIGIOUS_GUIDANCE,
        nameRes = R.string.agency_prh_answering_name,
        summaryRes = R.string.agency_prh_answering_summary,
        servicesRes = R.string.agency_prh_answering_services,
        phones = listOf(
            AgencyPhone("8001222100", isTollFreeKsa = true),
            AgencyPhone("8001222400", isTollFreeKsa = true),
            AgencyPhone("8001111935", isTollFreeKsa = true)
        ),
        officialUrl = "https://prh.gov.sa/ar/answering-the-questioners",
        sourceUrl = "https://prh.gov.sa/ar/answering-the-questioners",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "prh_main",
        category = AgencyCategory.RELIGIOUS_GUIDANCE,
        nameRes = R.string.agency_prh_main_name,
        summaryRes = R.string.agency_prh_main_summary,
        servicesRes = R.string.agency_prh_main_services,
        phones = emptyList(),
        officialUrl = "https://prh.gov.sa/ar/",
        sourceUrl = "https://prh.gov.sa/ar/",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "haramain_portal",
        category = AgencyCategory.HARAMAIN_SERVICES,
        nameRes = R.string.agency_haramain_name,
        summaryRes = R.string.agency_haramain_summary,
        servicesRes = R.string.agency_haramain_services,
        phones = emptyList(),
        officialUrl = "https://alharamain.gov.sa/public/?page=home_ar",
        sourceUrl = "https://alharamain.gov.sa/public/?page=home_ar",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "nusuk",
        category = AgencyCategory.HAJJ_UMRAH,
        nameRes = R.string.agency_nusuk_name,
        summaryRes = R.string.agency_nusuk_summary,
        servicesRes = R.string.agency_nusuk_services,
        phones = emptyList(),
        officialUrl = "https://www.nusuk.sa/",
        sourceUrl = "https://www.nusuk.sa/",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "haj_ministry",
        category = AgencyCategory.HAJJ_UMRAH,
        nameRes = R.string.agency_haj_name,
        summaryRes = R.string.agency_haj_summary,
        servicesRes = R.string.agency_haj_services,
        phones = emptyList(),
        officialUrl = "https://www.haj.gov.sa/",
        sourceUrl = "https://www.haj.gov.sa/",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "moh",
        category = AgencyCategory.HEALTH_EMERGENCY,
        nameRes = R.string.agency_moh_name,
        summaryRes = R.string.agency_moh_summary,
        servicesRes = R.string.agency_moh_services,
        phones = emptyList(),
        officialUrl = "https://www.moh.gov.sa/",
        sourceUrl = "https://www.moh.gov.sa/",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "srca",
        category = AgencyCategory.HEALTH_EMERGENCY,
        nameRes = R.string.agency_srca_name,
        summaryRes = R.string.agency_srca_summary,
        servicesRes = R.string.agency_srca_services,
        phones = emptyList(),
        officialUrl = "https://srca.org.sa/",
        sourceUrl = "https://srca.org.sa/",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    ),
    OfficialAgency(
        id = "hhr",
        category = AgencyCategory.TRANSPORT,
        nameRes = R.string.agency_hhr_name,
        summaryRes = R.string.agency_hhr_summary,
        servicesRes = R.string.agency_hhr_services,
        phones = emptyList(),
        officialUrl = "https://sar.hhr.sa/",
        sourceUrl = "https://sar.hhr.sa/",
        verifiedDate = DIRECTORY_VERIFIED_DATE
    )
)

fun filterOfficialAgencies(
    agencies: List<OfficialAgency>,
    category: AgencyCategory,
    query: String,
    searchableText: (OfficialAgency) -> String
): List<OfficialAgency> {
    val normalized = query.trim().lowercase()
    return agencies.filter { agency ->
        val matchesCategory = category == AgencyCategory.ALL || agency.category == category
        val matchesQuery = normalized.isEmpty() ||
            searchableText(agency).lowercase().contains(normalized) ||
            agency.phones.any { it.number.contains(normalized) } ||
            agency.officialUrl.lowercase().contains(normalized)
        matchesCategory && matchesQuery
    }
}
