package com.bignerdranch.android.zd2_v3.data

import android.content.Context
import org.json.JSONObject

class UserStore(context: Context) {
    private val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    fun saveName(name: String) {
        val json = JSONObject().put("name", name.trim()).toString()
        prefs.edit().putString("user", json).apply()
    }

    fun getName(): String? {
        val json = prefs.getString("user", null) ?: return null
        return try {
            JSONObject(json).getString("name")
        } catch (e: Exception) {
            null
        }
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
