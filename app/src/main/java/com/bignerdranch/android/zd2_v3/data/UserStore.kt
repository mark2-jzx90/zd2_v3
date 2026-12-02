package com.bignerdranch.android.zd2_v3.data

import android.content.Context

class UserStore(context: Context) {
    private val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    fun saveName(name: String) {
        prefs.edit().putString("name", name.trim()).apply()
    }

    fun getName(): String? = prefs.getString("name", null)

    fun clear() {
        prefs.edit().clear().apply()
    }
}
