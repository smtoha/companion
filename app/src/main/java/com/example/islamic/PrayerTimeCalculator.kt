package com.example.islamic

import com.example.data.UserSettings
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerName(val displayEn: String, val displayBn: String, val key: String) {
    FAJR("Fajr", "ফজর", "fajr"),
    DHUHR("Dhuhr", "যোহর", "dhuhr"),
    ASR("Asr", "আসর", "asr"),
    MAGHRIB("Maghrib", "মাগরিব", "maghrib"),
    ISHA("Isha", "ইশা", "isha")
}

data class DailyPrayerSchedule(
    val dateKey: String,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
) {
    val sehriEndMinutes: Int get() = (fajrMinutes - 10).coerceAtLeast(0)
    val iftarMinutes: Int get() = maghribMinutes

    fun timeMinutesFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> fajrMinutes
        PrayerName.DHUHR -> dhuhrMinutes
        PrayerName.ASR -> asrMinutes
        PrayerName.MAGHRIB -> maghribMinutes
        PrayerName.ISHA -> ishaMinutes
    }

    fun fivePrayers(): List<Pair<PrayerName, Int>> = listOf(
        PrayerName.FAJR to fajrMinutes,
        PrayerName.DHUHR to dhuhrMinutes,
        PrayerName.ASR to asrMinutes,
        PrayerName.MAGHRIB to maghribMinutes,
        PrayerName.ISHA to ishaMinutes
    )
}

data class NextPrayerInfo(
    val prayer: PrayerName,
    val triggerTimeMillis: Long,
    val formattedTime: String,
    val remainingMillis: Long
)

data class HijriDate(
    val day: Int,
    val monthNumber: Int,
    val monthNameEn: String,
    val monthNameBn: String,
    val year: Int
) {
    fun format(isBangla: Boolean): String =
        if (isBangla) "$day $monthNameBn, $year হিজরি"
        else "$day $monthNameEn $year AH"

    val isRamadan: Boolean get() = monthNumber == 9
}

data class RamadanDayEntry(
    val ramadanDay: Int,
    val dateKey: String,
    val displayDate: String,
    val sehriEnd: String,
    val iftar: String
)

/**
 * Astronomical prayer time calculator based on Jean Meeus / PrayTimes spherical trigonometry.
 * Supports configurable calculation methods, Hanafi/Shafi'i Asr shadow lengths, timezone/DST offsets,
 * and manual per-prayer minute adjustments.
 */
object PrayerTimeCalculator {

    private data class MethodAngles(
        val fajrAngle: Double,
        val ishaAngle: Double?, // null means fixed minutes after Maghrib (Umm al-Qura)
        val ishaMinutesAfterMaghrib: Int = 0
    )

    private fun methodParams(method: String): MethodAngles = when (method.uppercase()) {
        "MWL" -> MethodAngles(18.0, 17.0)
        "ISNA" -> MethodAngles(15.0, 15.0)
        "EGYPT" -> MethodAngles(19.5, 17.5)
        "MAKKAH" -> MethodAngles(18.5, null, 90)
        else -> MethodAngles(18.0, 18.0) // KARACHI (University of Islamic Sciences, Karachi — standard for Bangladesh/South Asia)
    }

    fun calculateForDate(
        calendar: Calendar,
        settings: UserSettings
    ): DailyPrayerSchedule {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = calendar.timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0
        val lat = settings.latitude
        val lng = settings.longitude
        val method = methodParams(settings.calculationMethod)
        val asrFactor = if (settings.asrJuristic.uppercase() == "HANAFI") 2.0 else 1.0

        val jd = julianDate(year, month, day) - lng / (15.0 * 24.0)
        val (declination, eqTime) = sunPosition(jd + 0.5)
        val dhuhrHours = fixHour(12.0 + tzOffsetHours - lng / 15.0 - eqTime)

        val sunriseAngle = 0.833
        val sunriseHours = dhuhrHours - sunAngleTime(sunriseAngle, lat, declination)
        val sunsetHours = dhuhrHours + sunAngleTime(sunriseAngle, lat, declination)
        val fajrHours = dhuhrHours - sunAngleTime(method.fajrAngle, lat, declination)

        val asrAngle = -radToDeg(atan(1.0 / (asrFactor + tan(degToRad(abs(lat - declination))))))
        val asrHours = dhuhrHours + sunAngleTime(asrAngle, lat, declination)

        val ishaHours = if (method.ishaAngle != null) {
            dhuhrHours + sunAngleTime(method.ishaAngle, lat, declination)
        } else {
            sunsetHours + method.ishaMinutesAfterMaghrib / 60.0
        }

        val fajrMin = (hoursToMinutes(fajrHours) + settings.fajrOffset).coerceIn(0, 1439)
        val sunriseMin = hoursToMinutes(sunriseHours).coerceIn(0, 1439)
        val dhuhrMin = (hoursToMinutes(dhuhrHours) + 2 + settings.dhuhrOffset).coerceIn(0, 1439)
        val asrMin = (hoursToMinutes(asrHours) + settings.asrOffset).coerceIn(0, 1439)
        val maghribMin = (hoursToMinutes(sunsetHours) + settings.maghribOffset).coerceIn(0, 1439)
        val ishaMin = (hoursToMinutes(ishaHours) + settings.ishaOffset).coerceIn(0, 1439)

        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return DailyPrayerSchedule(
            dateKey = dateKey,
            fajrMinutes = fajrMin,
            sunriseMinutes = sunriseMin,
            dhuhrMinutes = dhuhrMin,
            asrMinutes = asrMin,
            maghribMinutes = maghribMin,
            ishaMinutes = ishaMin
        )
    }

    fun computeNextPrayer(nowMillis: Long, settings: UserSettings): NextPrayerInfo {
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todaySchedule = calculateForDate(todayCal, settings)

        for ((prayer, mins) in todaySchedule.fivePrayers()) {
            val targetCal = (todayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, mins / 60)
                set(Calendar.MINUTE, mins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (targetCal.timeInMillis > nowMillis) {
                return NextPrayerInfo(
                    prayer = prayer,
                    triggerTimeMillis = targetCal.timeInMillis,
                    formattedTime = formatMinutes12h(mins),
                    remainingMillis = targetCal.timeInMillis - nowMillis
                )
            }
        }

        // All 5 prayers passed today -> Tomorrow's Fajr
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowSchedule = calculateForDate(tomorrowCal, settings)
        val fajrMin = tomorrowSchedule.fajrMinutes
        val targetCal = (tomorrowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, fajrMin / 60)
            set(Calendar.MINUTE, fajrMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return NextPrayerInfo(
            prayer = PrayerName.FAJR,
            triggerTimeMillis = targetCal.timeInMillis,
            formattedTime = formatMinutes12h(fajrMin),
            remainingMillis = (targetCal.timeInMillis - nowMillis).coerceAtLeast(0L)
        )
    }

    fun generateRamadanTimetable(settings: UserSettings, startCalendar: Calendar): List<RamadanDayEntry> {
        val list = mutableListOf<RamadanDayEntry>()
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        for (i in 0 until 30) {
            val cal = (startCalendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, i + settings.ramadanDayOffset)
            }
            val schedule = calculateForDate(cal, settings)
            val display = "${cal.get(Calendar.DAY_OF_MONTH)} ${monthNames[cal.get(Calendar.MONTH)]}"
            list.add(
                RamadanDayEntry(
                    ramadanDay = i + 1,
                    dateKey = schedule.dateKey,
                    displayDate = display,
                    sehriEnd = formatMinutes12h(schedule.sehriEndMinutes),
                    iftar = formatMinutes12h(schedule.iftarMinutes)
                )
            )
        }
        return list
    }

    /**
     * Kuwaity/Civil Tabular Hijri conversion from Gregorian date.
     */
    fun toHijriDate(calendar: Calendar, dayOffset: Int = 0): HijriDate {
        val cal = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, dayOffset) }
        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1
        val gDay = cal.get(Calendar.DAY_OF_MONTH)

        val jd = gregorianToJdn(gYear, gMonth, gDay)
        val l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toInt()
        var rem = l - 10631 * n + 354
        val j = (floor((10985 - rem) / 5316.0).toInt()) * (floor((50 * rem) / 17719.0).toInt()) +
            (floor(rem / 5670.0).toInt()) * (floor((43 * rem) / 15238.0).toInt())
        rem = rem - (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) + 29
        val hMonth = floor((24 * rem) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (rem - floor((709 * hMonth) / 24.0).toLong()).toInt().coerceIn(1, 30)
        val hYear = 30 * n + j - 30

        val monthsEn = arrayOf(
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
            "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
        )
        val monthsBn = arrayOf(
            "মুহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি",
            "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান",
            "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"
        )

        return HijriDate(
            day = hDay,
            monthNumber = hMonth,
            monthNameEn = monthsEn[hMonth - 1],
            monthNameBn = monthsBn[hMonth - 1],
            year = hYear
        )
    }

    fun formatMinutes12h(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        val hour24 = m / 60
        val minute = m % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + ((153L * m + 2) / 5) + 365L * y + y / 4 - y / 100 + y / 400 - 32045
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(degToRad(g)) + 0.020 * sin(degToRad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cos(degToRad(e)) * sin(degToRad(l)), cos(degToRad(l)))) / 15.0
        val decl = radToDeg(asin(sin(degToRad(e)) * sin(degToRad(l))))
        val eqTime = q / 15.0 - fixHour(ra)
        return decl to eqTime
    }

    private fun sunAngleTime(angle: Double, lat: Double, decl: Double): Double {
        val numerator = -sin(degToRad(angle)) - sin(degToRad(lat)) * sin(degToRad(decl))
        val denominator = cos(degToRad(lat)) * cos(degToRad(decl))
        val cosVal = (numerator / denominator).coerceIn(-1.0, 1.0)
        return radToDeg(acos(cosVal)) / 15.0
    }

    private fun hoursToMinutes(hours: Double): Int =
        kotlin.math.round(fixHour(hours) * 60.0).toInt()

    private fun degToRad(d: Double): Double = d * PI / 180.0
    private fun radToDeg(r: Double): Double = r * 180.0 / PI

    private fun fixAngle(a: Double): Double {
        var res = a - 360.0 * floor(a / 360.0)
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(h: Double): Double {
        var res = h - 24.0 * floor(h / 24.0)
        if (res < 0) res += 24.0
        return res
    }
}

object PresetCities {
    data class CityCoords(val name: String, val lat: Double, val lng: Double, val country: String)

    val list = listOf(
        CityCoords("Dhaka", 23.8103, 90.4125, "Bangladesh"),
        CityCoords("Chattogram", 22.3569, 91.7832, "Bangladesh"),
        CityCoords("Sylhet", 24.8949, 91.8687, "Bangladesh"),
        CityCoords("Rajshahi", 24.3745, 88.6042, "Bangladesh"),
        CityCoords("Khulna", 22.8456, 89.5403, "Bangladesh"),
        CityCoords("Makkah", 21.4225, 39.8262, "Saudi Arabia"),
        CityCoords("Madinah", 24.4672, 39.6112, "Saudi Arabia"),
        CityCoords("London", 51.5074, -0.1278, "UK"),
        CityCoords("New York", 40.7128, -74.0060, "USA"),
        CityCoords("Kuala Lumpur", 3.1390, 101.6869, "Malaysia")
    )
}
