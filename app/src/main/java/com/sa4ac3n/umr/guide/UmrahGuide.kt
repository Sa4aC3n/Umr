package com.sa4ac3n.umr.guide

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R

data class UmrahStep(
    val id: String,
    @StringRes val title: Int,
    @StringRes val body: Int,
    @StringRes val dua: Int?
)

val umrahSteps = listOf(
    UmrahStep("travel", R.string.guide_travel_title, R.string.guide_travel_body, R.string.guide_travel_dua),
    UmrahStep("prepare", R.string.guide_prepare_title, R.string.guide_prepare_body, null),
    UmrahStep("niyyah", R.string.guide_niyyah_title, R.string.guide_niyyah_body, R.string.guide_niyyah_dua),
    UmrahStep("talbiyah", R.string.guide_talbiyah_title, R.string.guide_talbiyah_body, R.string.guide_talbiyah_dua),
    UmrahStep("forbidden", R.string.guide_forbidden_title, R.string.guide_forbidden_body, null),
    UmrahStep("mosque", R.string.guide_mosque_title, R.string.guide_mosque_body, R.string.guide_mosque_dua),
    UmrahStep("tawaf", R.string.guide_tawaf_title, R.string.guide_tawaf_body, R.string.guide_tawaf_dua),
    UmrahStep("maqam", R.string.guide_maqam_title, R.string.guide_maqam_body, null),
    UmrahStep("safa", R.string.guide_safa_title, R.string.guide_safa_body, R.string.guide_safa_dua),
    UmrahStep("sai", R.string.guide_sai_title, R.string.guide_sai_body, null),
    UmrahStep("halq", R.string.guide_halq_title, R.string.guide_halq_body, null)
)
