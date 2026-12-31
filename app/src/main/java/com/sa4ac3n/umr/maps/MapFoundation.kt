package com.sa4ac3n.umr.maps

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R

enum class MapRegion(@StringRes val labelRes: Int) {
    MAKKAH(R.string.channel_makkah),
    HOLY_SITES(R.string.region_holy_sites),
    MADINAH(R.string.channel_madinah)
}

enum class MapPackState {
    PROVIDER_PENDING,
    AVAILABLE,
    DOWNLOADING,
    DOWNLOADED
}

data class OfflineMapPack(
    val id: String,
    val region: MapRegion,
    @StringRes val nameRes: Int,
    val state: MapPackState
)

enum class LandmarkCategory(@StringRes val labelRes: Int) {
    HARAM(R.string.landmark_cat_haram),
    RITUAL_SITE(R.string.landmark_cat_ritual),
    TRANSPORT(R.string.landmark_cat_transport)
}

data class LandmarkReference(
    val id: String,
    val region: MapRegion,
    val category: LandmarkCategory,
    @StringRes val nameRes: Int,
    @StringRes val detailRes: Int
)

/** Abstraction for offline vector map pack management (MapLibre candidate; licensed tiles pending). */
interface OfflineMapPackRepository {
    fun listPacks(): List<OfflineMapPack>
    fun listLandmarks(region: MapRegion? = null): List<LandmarkReference>
}

class FoundationMapPackRepository : OfflineMapPackRepository {
    private val packs = listOf(
        OfflineMapPack("pack_makkah", MapRegion.MAKKAH, R.string.pack_makkah_name, MapPackState.PROVIDER_PENDING),
        OfflineMapPack("pack_holy_sites", MapRegion.HOLY_SITES, R.string.pack_holy_sites_name, MapPackState.PROVIDER_PENDING),
        OfflineMapPack("pack_madinah", MapRegion.MADINAH, R.string.pack_madinah_name, MapPackState.PROVIDER_PENDING)
    )

    private val landmarks = listOf(
        LandmarkReference("lm_haram_makkah", MapRegion.MAKKAH, LandmarkCategory.HARAM, R.string.lm_haram_makkah, R.string.lm_haram_makkah_desc),
        LandmarkReference("lm_safa_marwa", MapRegion.MAKKAH, LandmarkCategory.RITUAL_SITE, R.string.lm_safa_marwa, R.string.lm_safa_marwa_desc),
        LandmarkReference("lm_hhr_makkah", MapRegion.MAKKAH, LandmarkCategory.TRANSPORT, R.string.lm_hhr_makkah, R.string.lm_hhr_makkah_desc),
        LandmarkReference("lm_mina", MapRegion.HOLY_SITES, LandmarkCategory.RITUAL_SITE, R.string.lm_mina, R.string.lm_mina_desc),
        LandmarkReference("lm_arafat", MapRegion.HOLY_SITES, LandmarkCategory.RITUAL_SITE, R.string.lm_arafat, R.string.lm_arafat_desc),
        LandmarkReference("lm_muzdalifah", MapRegion.HOLY_SITES, LandmarkCategory.RITUAL_SITE, R.string.lm_muzdalifah, R.string.lm_muzdalifah_desc),
        LandmarkReference("lm_haram_madinah", MapRegion.MADINAH, LandmarkCategory.HARAM, R.string.lm_haram_madinah, R.string.lm_haram_madinah_desc),
        LandmarkReference("lm_hhr_madinah", MapRegion.MADINAH, LandmarkCategory.TRANSPORT, R.string.lm_hhr_madinah, R.string.lm_hhr_madinah_desc)
    )

    override fun listPacks(): List<OfflineMapPack> = packs

    override fun listLandmarks(region: MapRegion?): List<LandmarkReference> =
        if (region == null) landmarks else landmarks.filter { it.region == region }
}
