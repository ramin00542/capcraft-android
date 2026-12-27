// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui

import android.app.ActivityManager
import android.content.Context

/**
 * Preview quality: the cap on the preview frame's short side. Export is
 * never affected. "Auto" picks by device memory: mid-range phones (the
 * ones that lagged at 720) get 540, stronger ones 720.
 */
object PreviewQuality {
    private const val PREFS = "capcraft-settings"
    private const val KEY = "preview-quality"
    val OPTIONS = listOf("auto", "720", "540", "360")

    fun selected(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "auto") ?: "auto"

    fun select(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, value).apply()
    }

    fun next(context: Context): String {
        val options = OPTIONS
        val value = options[(options.indexOf(selected(context)) + 1) % options.size]
        select(context, value)
        return value
    }

    /** The short-side cap in pixels for the current selection. */
    fun capPx(context: Context): Float = when (selected(context)) {
        "720" -> 720f
        "540" -> 540f
        "360" -> 360f
        else -> if (totalRamGb(context) >= 8.0) 720f else 540f
    }

    private fun totalRamGb(context: Context): Double = runCatching {
        val info = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        info.totalMem / 1_073_741_824.0
    }.getOrDefault(6.0)
}
