package com.bignerdranch.android.zd2_v3.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AirApi {
    // Лёгкий публичный API без ключа
    private const val URL_STR =
        "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=55.7558&longitude=37.6173&current=european_aqi,pm2_5"

    suspend fun fetch(): String = withContext(Dispatchers.IO) {
        val conn = (URL(URL_STR).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
        }
        try {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val cur = JSONObject(text).getJSONObject("current")
            val aqi = cur.getInt("european_aqi")
            val pm = cur.getDouble("pm2_5")
            "AQI: $aqi, PM2.5: $pm"
        } finally {
            conn.disconnect()
        }
    }
}
