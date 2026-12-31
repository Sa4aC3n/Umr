package com.sa4ac3n.umr.prayer

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

const val KAABA_LATITUDE = 21.422487
const val KAABA_LONGITUDE = 39.826206

enum class AsrSchool { STANDARD, HANAFI }

data class PrayerCity(
    val id: String,
    @StringRes val nameRes: Int,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
    val method: PrayerMethod = PrayerMethod.UMM_AL_QURA
) {
    /** UTC offset on the given date, so that daylight saving time is included. */
    fun utcOffsetHours(year: Int, month: Int, day: Int): Double {
        val noon = GregorianCalendar(TimeZone.getTimeZone(zoneId)).apply {
            clear()
            set(year, month - 1, day, 12, 0)
        }
        return noon.timeZone.getOffset(noon.timeInMillis) / 3_600_000.0
    }
}

enum class PrayerMethod(val fajrDepression: Double, val ishaDepression: Double?) {
    /** Isha is a fixed interval after Maghrib: 90 minutes, 120 in Ramadan. */
    UMM_AL_QURA(18.5, null),
    EGYPTIAN(19.5, 17.5)
}

val presetPrayerCities = listOf(
    PrayerCity("makkah", R.string.channel_makkah, 21.4225, 39.8262, "Asia/Riyadh"),
    PrayerCity("madinah", R.string.channel_madinah, 24.4672, 39.6111, "Asia/Riyadh"),
    PrayerCity("jeddah", R.string.city_jeddah, 21.4858, 39.1925, "Asia/Riyadh"),
    PrayerCity("riyadh", R.string.city_riyadh, 24.7136, 46.6753, "Asia/Riyadh"),
    PrayerCity("cairo", R.string.city_cairo, 30.0444, 31.2357, "Africa/Cairo", PrayerMethod.EGYPTIAN),
    PrayerCity("istanbul", R.string.city_istanbul, 41.0082, 28.9784, "Europe/Istanbul"),
    PrayerCity("jakarta", R.string.city_jakarta, -6.2088, 106.8456, "Asia/Jakarta"),
    PrayerCity("kuala_lumpur", R.string.city_kuala_lumpur, 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
    PrayerCity("london", R.string.city_london, 51.5072, -0.1276, "Europe/London")
)

data class DailyPrayerTimes(
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
)

/** Pure offline astronomical calculator. */
object PrayerCalculator {
    private const val SUNRISE_DEPRESSION_DEG = 0.833

    fun calculate(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        utcOffsetHours: Double,
        asrSchool: AsrSchool = AsrSchool.STANDARD,
        method: PrayerMethod = PrayerMethod.UMM_AL_QURA,
        isRamadan: Boolean = false
    ): DailyPrayerTimes {
        val jd = julianDay(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = normalizeDeg(357.529 + 0.98560028 * d)
        val q = normalizeDeg(280.459 + 0.98564736 * d)
        val l = normalizeDeg(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val raHours = normalizeHours(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
        val declDeg = asinDeg(sinDeg(e) * sinDeg(l))
        var eqtHours = q / 15.0 - raHours
        while (eqtHours > 12.0) eqtHours -= 24.0
        while (eqtHours < -12.0) eqtHours += 24.0

        val solarNoon = 12.0 + utcOffsetHours - longitude / 15.0 - eqtHours

        val fajrHours = solarNoon - hourAngleForDepression(method.fajrDepression, latitude, declDeg)
        val sunriseHours = solarNoon - hourAngleForDepression(SUNRISE_DEPRESSION_DEG, latitude, declDeg)
        val dhuhrHours = solarNoon + 1.0 / 60.0
        val shadowFactor = if (asrSchool == AsrSchool.HANAFI) 2.0 else 1.0
        val asrHours = solarNoon + hourAngleForAsr(shadowFactor, latitude, declDeg)
        val maghribHours = solarNoon + hourAngleForDepression(SUNRISE_DEPRESSION_DEG, latitude, declDeg)
        val ishaHours = method.ishaDepression
            ?.let { solarNoon + hourAngleForDepression(it, latitude, declDeg) }
            ?: (maghribHours + if (isRamadan) 2.0 else 1.5)

        return DailyPrayerTimes(
            fajrMinutes = hoursToMinutes(fajrHours),
            sunriseMinutes = hoursToMinutes(sunriseHours),
            dhuhrMinutes = hoursToMinutes(dhuhrHours),
            asrMinutes = hoursToMinutes(asrHours),
            maghribMinutes = hoursToMinutes(maghribHours),
            ishaMinutes = hoursToMinutes(ishaHours)
        )
    }

    /** Great-circle initial bearing from (latitude, longitude) to the Ka'bah in degrees [0, 360). */
    fun qiblaBearingDegrees(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)
        val y = sin(deltaLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(deltaLambda)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    /** Great-circle Haversine distance to the Ka'bah in kilometers. */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2.0 * earthRadiusKm * atan2(sqrt(a), sqrt(1.0 - a))
    }

    fun formatMinutes(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return "%02d:%02d".format(h, m)
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hourAngleForDepression(depressionDeg: Double, latDeg: Double, declDeg: Double): Double {
        val cosH = (-sinDeg(depressionDeg) - sinDeg(latDeg) * sinDeg(declDeg)) /
            (cosDeg(latDeg) * cosDeg(declDeg))
        return acosDeg(cosH.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun hourAngleForAsr(shadowFactor: Double, latDeg: Double, declDeg: Double): Double {
        val angleRad = atan(1.0 / (shadowFactor + tan(Math.toRadians(abs(latDeg - declDeg)))))
        val sinAlt = sin(angleRad)
        val cosH = (sinAlt - sinDeg(latDeg) * sinDeg(declDeg)) /
            (cosDeg(latDeg) * cosDeg(declDeg))
        return acosDeg(cosH.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun hoursToMinutes(hours: Double): Int {
        val normalized = ((hours % 24.0) + 24.0) % 24.0
        return (normalized * 60.0).roundToInt() % 1440
    }

    private fun normalizeDeg(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0
    private fun normalizeHours(h: Double): Double = ((h % 24.0) + 24.0) % 24.0
    private fun sinDeg(deg: Double): Double = sin(deg * PI / 180.0)
    private fun cosDeg(deg: Double): Double = cos(deg * PI / 180.0)
    private fun asinDeg(x: Double): Double = asin(x) * 180.0 / PI
    private fun acosDeg(x: Double): Double = acos(x) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
}
