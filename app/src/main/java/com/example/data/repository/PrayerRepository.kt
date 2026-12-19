package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.util.Log
import com.example.data.local.CachedPrayerTimesEntity
import com.example.data.local.PrayerSettingsEntity
import com.example.data.local.TarteeliDao
import com.example.data.model.*
import com.example.data.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

class PrayerRepository(private val dao: TarteeliDao) {

    val prayerSettings: Flow<PrayerSettings> = dao.getPrayerSettings().map { entity ->
        if (entity != null) {
            PrayerSettings(
                isAutoLocation = entity.isAutoLocation,
                country = entity.country,
                countryArabic = entity.countryArabic,
                city = entity.city,
                cityArabic = entity.cityArabic,
                latitude = entity.latitude,
                longitude = entity.longitude,
                calculationMethodId = entity.calculationMethodId,
                juristicMethodId = entity.juristicMethodId,
                fajrAdjustmentMinutes = entity.fajrAdjustmentMinutes,
                dhuhrAdjustmentMinutes = entity.dhuhrAdjustmentMinutes,
                asrAdjustmentMinutes = entity.asrAdjustmentMinutes,
                maghribAdjustmentMinutes = entity.maghribAdjustmentMinutes,
                ishaAdjustmentMinutes = entity.ishaAdjustmentMinutes,
                notificationsEnabled = entity.notificationsEnabled,
                lastUpdatedTimestamp = entity.lastUpdatedTimestamp
            )
        } else {
            PrayerSettings() // Default Cairo, Egypt
        }
    }

    suspend fun getSettingsOnce(): PrayerSettings {
        val entity = dao.getPrayerSettingsOnce()
        return if (entity != null) {
            PrayerSettings(
                isAutoLocation = entity.isAutoLocation,
                country = entity.country,
                countryArabic = entity.countryArabic,
                city = entity.city,
                cityArabic = entity.cityArabic,
                latitude = entity.latitude,
                longitude = entity.longitude,
                calculationMethodId = entity.calculationMethodId,
                juristicMethodId = entity.juristicMethodId,
                fajrAdjustmentMinutes = entity.fajrAdjustmentMinutes,
                dhuhrAdjustmentMinutes = entity.dhuhrAdjustmentMinutes,
                asrAdjustmentMinutes = entity.asrAdjustmentMinutes,
                maghribAdjustmentMinutes = entity.maghribAdjustmentMinutes,
                ishaAdjustmentMinutes = entity.ishaAdjustmentMinutes,
                notificationsEnabled = entity.notificationsEnabled,
                lastUpdatedTimestamp = entity.lastUpdatedTimestamp
            )
        } else {
            val defaultSettings = PrayerSettings()
            savePrayerSettings(defaultSettings)
            defaultSettings
        }
    }

    suspend fun savePrayerSettings(settings: PrayerSettings) {
        dao.insertOrUpdatePrayerSettings(
            PrayerSettingsEntity(
                id = 1,
                isAutoLocation = settings.isAutoLocation,
                country = settings.country,
                countryArabic = settings.countryArabic,
                city = settings.city,
                cityArabic = settings.cityArabic,
                latitude = settings.latitude,
                longitude = settings.longitude,
                calculationMethodId = settings.calculationMethodId,
                juristicMethodId = settings.juristicMethodId,
                fajrAdjustmentMinutes = settings.fajrAdjustmentMinutes,
                dhuhrAdjustmentMinutes = settings.dhuhrAdjustmentMinutes,
                asrAdjustmentMinutes = settings.asrAdjustmentMinutes,
                maghribAdjustmentMinutes = settings.maghribAdjustmentMinutes,
                ishaAdjustmentMinutes = settings.ishaAdjustmentMinutes,
                notificationsEnabled = settings.notificationsEnabled,
                lastUpdatedTimestamp = System.currentTimeMillis()
            )
        )
    }

    /**
     * Fetches live prayer times from the Aladhan API with offline fallback.
     */
    suspend fun loadPrayerTimes(settings: PrayerSettings): PrayerTimesData = withContext(Dispatchers.IO) {
        val todayDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cacheKey = "${settings.city}_${settings.country}_$todayDateStr"

        try {
            val response = if (settings.isAutoLocation) {
                ApiClient.prayerApiService.getTimingsByCoordinates(
                    latitude = settings.latitude,
                    longitude = settings.longitude,
                    method = settings.calculationMethodId,
                    school = settings.juristicMethodId
                )
            } else {
                ApiClient.prayerApiService.getTimingsByCity(
                    city = settings.city,
                    country = settings.country,
                    method = settings.calculationMethodId,
                    school = settings.juristicMethodId
                )
            }

            val timings = response.data?.timings
            if (timings != null && timings.fajr != null) {
                val fajrRaw = cleanTimeStr(timings.fajr)
                val sunriseRaw = cleanTimeStr(timings.sunrise ?: "06:00")
                val dhuhrRaw = cleanTimeStr(timings.dhuhr ?: "12:00")
                val asrRaw = cleanTimeStr(timings.asr ?: "15:30")
                val maghribRaw = cleanTimeStr(timings.maghrib ?: "18:00")
                val ishaRaw = cleanTimeStr(timings.isha ?: "19:30")

                // Hijri date from API
                val hijriObj = response.data.date?.hijri
                val hijriDay = hijriObj?.day ?: "1"
                val hijriMonthAr = hijriObj?.month?.ar ?: "رمضان"
                val hijriYear = hijriObj?.year ?: "1448"
                val hijriFormatted = "$hijriDay $hijriMonthAr $hijriYear هـ"

                val gregorianFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
                val gregorianFormatted = gregorianFormat.format(Date())

                val locationLabel = if (settings.isAutoLocation) {
                    if (settings.cityArabic.isBlank() || settings.cityArabic == "موقعك الحالي") "موقعك الحالي (تلقائي)"
                    else "${settings.cityArabic} (تلقائي)"
                } else {
                    "${settings.cityArabic}، ${settings.countryArabic}"
                }

                // Cache in Room
                dao.insertCachedPrayerTimes(
                    CachedPrayerTimesEntity(
                        cacheKey = cacheKey,
                        locationTitle = locationLabel,
                        fajrTime = fajrRaw,
                        sunriseTime = sunriseRaw,
                        dhuhrTime = dhuhrRaw,
                        asrTime = asrRaw,
                        maghribTime = maghribRaw,
                        ishaTime = ishaRaw,
                        hijriDate = hijriFormatted,
                        gregorianDate = gregorianFormatted,
                        timestamp = System.currentTimeMillis()
                    )
                )

                return@withContext buildPrayerTimesData(
                    fajrMinutes = parseMinutes(fajrRaw) + settings.fajrAdjustmentMinutes,
                    sunriseMinutes = parseMinutes(sunriseRaw),
                    dhuhrMinutes = parseMinutes(dhuhrRaw) + settings.dhuhrAdjustmentMinutes,
                    asrMinutes = parseMinutes(asrRaw) + settings.asrAdjustmentMinutes,
                    maghribMinutes = parseMinutes(maghribRaw) + settings.maghribAdjustmentMinutes,
                    ishaMinutes = parseMinutes(ishaRaw) + settings.ishaAdjustmentMinutes,
                    hijriDate = hijriFormatted,
                    gregorianDate = gregorianFormatted,
                    locationName = locationLabel,
                    methodName = PrayerLocationsDataProvider.getCalculationMethodName(settings.calculationMethodId),
                    isLiveApi = true
                )
            }
        } catch (e: Exception) {
            Log.e("PrayerRepository", "Error fetching prayer times from API, fallback to cache or math calculation: ${e.message}")
        }

        // Try local Room Cache
        val cached = dao.getCachedPrayerTimes(cacheKey)
        if (cached != null) {
            return@withContext buildPrayerTimesData(
                fajrMinutes = parseMinutes(cached.fajrTime) + settings.fajrAdjustmentMinutes,
                sunriseMinutes = parseMinutes(cached.sunriseTime),
                dhuhrMinutes = parseMinutes(cached.dhuhrTime) + settings.dhuhrAdjustmentMinutes,
                asrMinutes = parseMinutes(cached.asrTime) + settings.asrAdjustmentMinutes,
                maghribMinutes = parseMinutes(cached.maghribTime) + settings.maghribAdjustmentMinutes,
                ishaMinutes = parseMinutes(cached.ishaTime) + settings.ishaAdjustmentMinutes,
                hijriDate = cached.hijriDate,
                gregorianDate = cached.gregorianDate,
                locationName = cached.locationTitle,
                methodName = PrayerLocationsDataProvider.getCalculationMethodName(settings.calculationMethodId),
                isLiveApi = false
            )
        }

        // Fallback: Mathematical Astronomical Computation
        return@withContext calculatePrayerTimesMathematically(settings)
    }

    private fun cleanTimeStr(raw: String): String {
        return raw.split(" ")[0].trim()
    }

    private fun parseMinutes(timeStr: String): Int {
        val parts = timeStr.split(":")
        if (parts.size >= 2) {
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            return h * 60 + m
        }
        return 0
    }

    private fun buildPrayerTimesData(
        fajrMinutes: Int,
        sunriseMinutes: Int,
        dhuhrMinutes: Int,
        asrMinutes: Int,
        maghribMinutes: Int,
        ishaMinutes: Int,
        hijriDate: String,
        gregorianDate: String,
        locationName: String,
        methodName: String,
        isLiveApi: Boolean
    ): PrayerTimesData {
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)
        val currentTotalMinutes = currentHour * 60 + currentMinute

        val prayersList = listOf(
            Triple("الفجر", "Fajr", fajrMinutes),
            Triple("الشروق", "Sunrise", sunriseMinutes),
            Triple("الظهر", "Dhuhr", dhuhrMinutes),
            Triple("العصر", "Asr", asrMinutes),
            Triple("المغرب", "Maghrib", maghribMinutes),
            Triple("العشاء", "Isha", ishaMinutes)
        )

        var nextPrayerIndex = 0
        var foundNext = false
        for (i in prayersList.indices) {
            if (currentTotalMinutes < prayersList[i].third) {
                nextPrayerIndex = i
                foundNext = true
                break
            }
        }

        if (!foundNext) {
            // Next is tomorrow's Fajr
            nextPrayerIndex = 0
        }

        val nextPrayer = prayersList[nextPrayerIndex]
        val minutesRemaining = if (foundNext) {
            nextPrayer.third - currentTotalMinutes
        } else {
            (24 * 60 - currentTotalMinutes) + fajrMinutes
        }

        val remHours = minutesRemaining / 60
        val remMins = minutesRemaining % 60
        val timeRemainingFormatted = if (remHours > 0) {
            "باقي $remHours ساعة و $remMins دقيقة"
        } else {
            "باقي $remMins دقيقة"
        }

        fun formatTime(minutes: Int): String {
            val positiveMins = (minutes % (24 * 60) + 24 * 60) % (24 * 60)
            val h = positiveMins / 60
            val m = positiveMins % 60
            val isPm = h >= 12
            val h12 = if (h % 12 == 0) 12 else h % 12
            val mStr = if (m < 10) "0$m" else "$m"
            val period = if (isPm) "م" else "ص"
            // مسافة غير قابلة للكسر: الوقت و«ص/م» ما يتقسموش على سطرين
            return "$h12:$mStr\u00A0$period"
        }

        fun createItem(index: Int, icon: String): PrayerTimeItem {
            val (arabic, english, mins) = prayersList[index]
            val isNext = index == nextPrayerIndex
            val isPassed = if (foundNext) mins < currentTotalMinutes else true
            return PrayerTimeItem(
                nameArabic = arabic,
                nameEnglish = english,
                timeFormatted = formatTime(mins),
                hour24 = (mins / 60) % 24,
                minute = mins % 60,
                isNext = isNext,
                isPassed = isPassed && !isNext,
                iconName = icon
            )
        }

        // Imsak & Midnight calculations
        val imsakMins = fajrMinutes - 10
        val midnightMins = (maghribMinutes + (if (fajrMinutes < maghribMinutes) fajrMinutes + 24 * 60 else fajrMinutes)) / 2

        val imsakItem = PrayerTimeItem(
            nameArabic = "الإمساك",
            nameEnglish = "Imsak",
            timeFormatted = formatTime(imsakMins),
            hour24 = (imsakMins / 60) % 24,
            minute = imsakMins % 60,
            isNext = false,
            isPassed = currentTotalMinutes > imsakMins,
            iconName = "imsak"
        )

        val midnightItem = PrayerTimeItem(
            nameArabic = "منتصف الليل",
            nameEnglish = "Midnight",
            timeFormatted = formatTime(midnightMins),
            hour24 = (midnightMins / 60) % 24,
            minute = midnightMins % 60,
            isNext = false,
            isPassed = currentTotalMinutes > midnightMins,
            iconName = "midnight"
        )

        return PrayerTimesData(
            fajr = createItem(0, "fajr"),
            sunrise = createItem(1, "sunrise"),
            dhuhr = createItem(2, "dhuhr"),
            asr = createItem(3, "asr"),
            maghrib = createItem(4, "maghrib"),
            isha = createItem(5, "isha"),
            imsak = imsakItem,
            midnight = midnightItem,
            nextPrayerName = nextPrayer.first,
            timeRemainingFormatted = timeRemainingFormatted,
            hijriDateFormatted = hijriDate,
            gregorianDateFormatted = gregorianDate,
            locationName = locationName,
            calculationMethodName = methodName,
            isLiveApi = isLiveApi
        )
    }

    /**
     * Solar astronomical calculation engine for calculating accurate prayer times offline.
     */
    private fun calculatePrayerTimesMathematically(settings: PrayerSettings): PrayerTimesData {
        val calendar = Calendar.getInstance()
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val lat = settings.latitude
        val lng = settings.longitude

        // Approximate timezone from longitude or standard offset
        val timezoneOffsetHours = (TimeZone.getDefault().rawOffset / (1000.0 * 3600.0))

        // Solar Declination & Equation of Time
        val gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        val eqtime = 229.18 * (0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) - 0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma))
        val decl = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) - 0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) - 0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)

        // Solar Noon in minutes from midnight
        val solarNoonMinutes = (12.0 * 60.0) + (timezoneOffsetHours * 60.0) - (lng * 4.0) - eqtime

        // Angles depending on calculation method
        val (fajrAngle, ishaAngle, ishaFixedMinutes) = when (settings.calculationMethodId) {
            4 -> Triple(18.5, 0.0, 90.0) // Umm Al-Qura
            3 -> Triple(18.0, 17.0, 0.0) // MWL
            2 -> Triple(15.0, 15.0, 0.0) // ISNA
            1 -> Triple(18.0, 18.0, 0.0) // Karachi
            8 -> Triple(18.2, 0.0, 90.0) // Dubai
            13 -> Triple(18.0, 17.0, 0.0) // Diyanet
            12 -> Triple(12.0, 12.0, 0.0) // UOIF
            else -> Triple(19.5, 17.5, 0.0) // Egyptian General Authority of Survey (5)
        }

        fun hourAngle(angleDegrees: Double): Double {
            val latRad = Math.toRadians(lat)
            val declRad = decl
            val angleRad = Math.toRadians(-angleDegrees)
            val cosHA = (sin(angleRad) - sin(latRad) * sin(declRad)) / (cos(latRad) * cos(declRad))
            val clamped = cosHA.coerceIn(-1.0, 1.0)
            return Math.toDegrees(acos(clamped)) * 4.0 // 4 minutes per degree
        }

        // Sunrise & Sunset angle (approx 0.833 degrees depression)
        val sunRiseSetAngle = 0.8333
        val sunriseSunsetHA = hourAngle(sunRiseSetAngle)

        val sunriseMins = (solarNoonMinutes - sunriseSunsetHA).toInt()
        val maghribMins = (solarNoonMinutes + sunriseSunsetHA).toInt()

        // Fajr
        val fajrHA = hourAngle(fajrAngle)
        val fajrMins = (solarNoonMinutes - fajrHA).toInt()

        // Dhuhr
        val dhuhrMins = (solarNoonMinutes + 4.0).toInt() // small buffer after zenith

        // Asr
        val shadowFactor = if (settings.juristicMethodId == 1) 2.0 else 1.0 // 1 for Shafi, 2 for Hanafi
        val asrAngle = -Math.toDegrees(atan(1.0 / (shadowFactor + tan(abs(Math.toRadians(lat) - decl)))))
        val asrHA = hourAngle(-asrAngle)
        val asrMins = (solarNoonMinutes + asrHA).toInt()

        // Isha
        val ishaMins = if (ishaFixedMinutes > 0.0) {
            maghribMins + ishaFixedMinutes.toInt()
        } else {
            val ishaHA = hourAngle(ishaAngle)
            (solarNoonMinutes + ishaHA).toInt()
        }

        val gregorianFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
        val gregorianFormatted = gregorianFormat.format(Date())

        val hijriFormatted = com.example.data.more.HijriUtils.formatted(calendar)

        val locationLabel = if (settings.isAutoLocation) {
            "${settings.cityArabic} (حساب دقيق)"
        } else {
            "${settings.cityArabic}، ${settings.countryArabic}"
        }

        return buildPrayerTimesData(
            fajrMinutes = fajrMins + settings.fajrAdjustmentMinutes,
            sunriseMinutes = sunriseMins,
            dhuhrMinutes = dhuhrMins + settings.dhuhrAdjustmentMinutes,
            asrMinutes = asrMins + settings.asrAdjustmentMinutes,
            maghribMinutes = maghribMins + settings.maghribAdjustmentMinutes,
            ishaMinutes = ishaMins + settings.ishaAdjustmentMinutes,
            hijriDate = hijriFormatted,
            gregorianDate = gregorianFormatted,
            locationName = locationLabel,
            methodName = PrayerLocationsDataProvider.getCalculationMethodName(settings.calculationMethodId),
            isLiveApi = false
        )
    }

    /**
     * Automatic Location Detection using Android LocationManager and Geocoder
     */
    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(context: Context): Triple<Double, Double, Pair<String, String>>? = withContext(Dispatchers.IO) {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext null

            val providers = locationManager.getProviders(true)
            var bestLocation: Location? = null

            for (provider in providers) {
                val loc = locationManager.getLastKnownLocation(provider) ?: continue
                if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                    bestLocation = loc
                }
            }

            if (bestLocation != null) {
                val lat = bestLocation.latitude
                val lng = bestLocation.longitude

                // Reverse Geocoding to get City & Country
                var cityArabic = "موقعك الحالي"
                var countryArabic = ""
                var cityEnglish = "Current Location"
                var countryEnglish = ""

                try {
                    // جوجل بترجع فاضي أول مرة كتير، فبنجرب مرتين وبناخد أول حقل فيه اسم مدينة
                    val geocoder = Geocoder(context, Locale("ar"))
                    var addr: android.location.Address? = null
                    for (attempt in 1..2) {
                        val addresses = try { geocoder.getFromLocation(lat, lng, 1) } catch (_: Exception) { null }
                        if (!addresses.isNullOrEmpty()) { addr = addresses[0]; break }
                        if (attempt == 1) try { Thread.sleep(250) } catch (_: Exception) {}
                    }
                    if (addr != null) {
                        val locality = addr.locality
                            ?: addr.subAdminArea
                            ?: addr.adminArea
                            ?: addr.subLocality
                        val country = addr.countryName
                        if (!locality.isNullOrBlank()) cityArabic = locality
                        if (!country.isNullOrBlank()) countryArabic = country
                    }

                    val geocoderEn = Geocoder(context, Locale.US)
                    val addressesEn = geocoderEn.getFromLocation(lat, lng, 1)
                    if (!addressesEn.isNullOrEmpty()) {
                        val addrEn = addressesEn[0]
                        cityEnglish = addrEn.locality ?: addrEn.subAdminArea ?: addrEn.adminArea ?: "Location"
                        countryEnglish = addrEn.countryName ?: ""
                    }
                } catch (geoEx: Exception) {
                    Log.e("PrayerRepository", "Geocoder failed, using coordinates: ${geoEx.message}")
                }

                return@withContext Triple(lat, lng, Pair(cityArabic, countryArabic))
            }
        } catch (e: Exception) {
            Log.e("PrayerRepository", "Error detecting location: ${e.message}")
        }
        return@withContext null
    }

    fun getInitialPrayerTimes(): PrayerTimesData {
        val defaultSettings = PrayerSettings()
        return calculatePrayerTimesMathematically(defaultSettings)
    }
}
