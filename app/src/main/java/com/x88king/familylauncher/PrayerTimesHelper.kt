package com.x88king.familylauncher

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

data class PrayerTimings(
    val fajr: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val hijriDate: String = ""
)

object PrayerTimesHelper {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun fetchTodayTimings(
        context: Context,
        city: String,
        country: String,
        callback: (PrayerTimings) -> Unit
    ) {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val fallback = PrayerTimings(
            fajr = prefs.getString("cache_fajr", "05:15") ?: "05:15",
            dhuhr = prefs.getString("cache_dhuhr", "12:35") ?: "12:35",
            asr = prefs.getString("cache_asr", "15:50") ?: "15:50",
            maghrib = prefs.getString("cache_maghrib", "18:20") ?: "18:20",
            isha = prefs.getString("cache_isha", "19:45") ?: "19:45",
            hijriDate = prefs.getString("cache_hijri", "") ?: ""
        )

        // عرض القيم المحفوظة فوراً ريثما يتم التحديث من الإنترنت
        mainHandler.post { callback(fallback) }

        executor.execute {
            try {
                val encodedCity = URLEncoder.encode(city, "UTF-8")
                val encodedCountry = URLEncoder.encode(country, "UTF-8")
                val method = if (country.equals("Algeria", ignoreCase = true)) 19 else 3
                val endpoint = "https://api.aladhan.com/v1/timingsByCity?city=$encodedCity&country=$encodedCountry&method=$method"

                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    requestMethod = "GET"
                }

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val dataObj = JSONObject(body).getJSONObject("data")
                    val timingsJson = dataObj.getJSONObject("timings")
                    val hijriObj = dataObj.optJSONObject("date")?.optJSONObject("hijri")
                    val hijriText = if (hijriObj != null) {
                        val day = hijriObj.optString("day", "")
                        val monthAr = hijriObj.optJSONObject("month")?.optString("ar", "") ?: ""
                        val year = hijriObj.optString("year", "")
                        "$day $monthAr $year هـ".trim()
                    } else ""

                    val fresh = PrayerTimings(
                        fajr = timingsJson.getString("Fajr").take(5),
                        dhuhr = timingsJson.getString("Dhuhr").take(5),
                        asr = timingsJson.getString("Asr").take(5),
                        maghrib = timingsJson.getString("Maghrib").take(5),
                        isha = timingsJson.getString("Isha").take(5),
                        hijriDate = hijriText
                    )

                    prefs.edit()
                        .putString("cache_fajr", fresh.fajr)
                        .putString("cache_dhuhr", fresh.dhuhr)
                        .putString("cache_asr", fresh.asr)
                        .putString("cache_maghrib", fresh.maghrib)
                        .putString("cache_isha", fresh.isha)
                        .putString("cache_hijri", fresh.hijriDate)
                        .apply()

                    mainHandler.post { callback(fresh) }
                }
                conn.disconnect()
            } catch (_: Exception) {
                // في حال عدم توفر الإنترنت يتم الإبقاء على آخر مواقيت محفوظة
            }
        }
    }
}
