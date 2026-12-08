package com.example.launcher

import android.content.Context

/** Remembers which apps the user has pinned to the top of the home list. */
class PinStore(context: Context) {

    private val prefs = context.getSharedPreferences("pins", Context.MODE_PRIVATE)

    fun pinned(): List<String> =
        prefs.getStringSet(KEY, emptySet())!!.toList()

    fun isPinned(packageName: String): Boolean =
        prefs.getStringSet(KEY, emptySet())!!.contains(packageName)

    fun toggle(packageName: String) {
        val current = prefs.getStringSet(KEY, emptySet())!!.toMutableSet()
        if (!current.add(packageName)) current.remove(packageName)
        prefs.edit().putStringSet(KEY, current).apply()
    }

    private companion object {
        const val KEY = "pinned_packages"
    }
}
