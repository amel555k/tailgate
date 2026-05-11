package com.amko.tailgate.storage

import android.content.Context
import com.amko.tailgate.models.ServerEntry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object ServerStorage {
    private const val PREFS_NAME = "tailgate_prefs"
    private const val KEY_SERVERS = "servers"
    private const val KEY_THEME = "applied_theme"
    private val gson = Gson()

    fun saveServers(context: Context, servers: List<ServerEntry>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SERVERS, gson.toJson(servers)).apply()
    }

    fun loadServers(context: Context): List<ServerEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_SERVERS, null) ?: return emptyList()
        val type = object : TypeToken<List<ServerEntry>>() {}.type
        return try {
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveTheme(context: Context, distro: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME, distro).apply()
    }

    fun loadTheme(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, null)
    }
}