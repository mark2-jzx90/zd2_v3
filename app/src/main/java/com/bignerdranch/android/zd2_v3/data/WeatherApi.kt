package com.bignerdranch.android.zd2_v3.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object WeatherApi {
    private const val URL_STR =
        "https://api.open-meteo.com/v1/forecast?latitude=55.75&longitude=37.62&current=temperature_2m,uv_index"

    suspend fun fetch(): String = withContext(Dispatchers.IO) {
        val conn = (URL(URL_STR).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
        }
        try {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val cur = JSONObject(text).getJSONObject("current")
            val temp = cur.getDouble("temperature_2m")
            val uv = cur.getDouble("uv_index")
            "Температура: $temp°C\nУФ-индекс: ${uv.toInt()} (${uvLevel(uv)})"
        } finally {
            conn.disconnect()
        }
    }

    private fun uvLevel(uv: Double): String = when {
        uv < 3 -> "низкий"
        uv < 6 -> "умеренный"
        uv < 8 -> "высокий"
        uv < 11 -> "очень высокий"
        else -> "экстремальный"
    }
}
