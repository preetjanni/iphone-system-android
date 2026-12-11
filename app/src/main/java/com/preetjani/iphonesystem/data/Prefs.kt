package com.preetjani.iphonesystem.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** On-device storage for folders, bookmarks, notes, reminders, alarms, settings. */
object Prefs {
    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences("iphone_system", Context.MODE_PRIVATE)

    fun getString(context: Context, key: String, default: String = ""): String =
        prefs(context).getString(key, default) ?: default

    fun putString(context: Context, key: String, value: String) {
        prefs(context).edit().putString(key, value).apply()
    }

    fun getBoolean(context: Context, key: String, default: Boolean = false): Boolean =
        prefs(context).getBoolean(key, default)

    fun putBoolean(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
    }

    fun getJsonArray(context: Context, key: String): JSONArray =
        runCatching { JSONArray(getString(context, key, "[]")) }.getOrElse { JSONArray() }

    fun putJsonArray(context: Context, key: String, array: JSONArray) {
        putString(context, key, array.toString())
    }

    // ---- Folders: [{name, packages:[...]}] ----
    data class Folder(val name: String, val packages: List<String>)

    fun folders(context: Context): List<Folder> {
        val arr = getJsonArray(context, "folders")
        val out = mutableListOf<Folder>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val pkgs = mutableListOf<String>()
            val pa = o.optJSONArray("packages") ?: JSONArray()
            for (j in 0 until pa.length()) pkgs.add(pa.optString(j))
            out.add(Folder(o.optString("name", "Folder"), pkgs))
        }
        return out
    }

    fun saveFolders(context: Context, folders: List<Folder>) {
        val arr = JSONArray()
        for (f in folders) {
            val o = JSONObject()
            o.put("name", f.name)
            o.put("packages", JSONArray(f.packages))
            arr.put(o)
        }
        putJsonArray(context, "folders", arr)
    }

    fun wallpaperUri(context: Context): String = getString(context, "wallpaper_uri", "")
    fun setWallpaperUri(context: Context, uri: String) = putString(context, "wallpaper_uri", uri)

    fun lockScreenEnabled(context: Context): Boolean = getBoolean(context, "lock_enabled", false)
    fun setLockScreenEnabled(context: Context, enabled: Boolean) =
        putBoolean(context, "lock_enabled", enabled)
}
