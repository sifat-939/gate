package com.sifat.appgate

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

class GatePrefs(context: Context) {
    companion object {
        const val PREFS_NAME = "gate_prefs"
        const val KEY_GATED_PACKAGES = "gated_packages"
        const val KEY_BONUS_DATE = "bonus_date"
        const val KEY_BONUS_USED = "bonus_used"
        const val KEY_UNLOCK_DATE = "unlock_date"
        const val KEY_UNLOCK_COUNT = "unlock_count"

        const val DAILY_BONUS_LIMIT = 5
        const val BONUS_DURATION_MS = 180_000L
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun registerChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun todayDate(): String = LocalDate.now().toString()

    fun getGatedPackages(): Set<String> {
        return prefs.getStringSet(KEY_GATED_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    fun isAppGated(packageName: String): Boolean {
        return getGatedPackages().contains(packageName)
    }

    fun setAppGated(packageName: String, gated: Boolean) {
        val updated = getGatedPackages().toMutableSet()
        if (gated) {
            updated.add(packageName)
        } else {
            updated.remove(packageName)
        }
        prefs.edit().putStringSet(KEY_GATED_PACKAGES, updated).apply()
    }

    fun getBonusRemaining(today: String = todayDate()): Int {
        val savedDate = prefs.getString(KEY_BONUS_DATE, "")
        val used = if (savedDate == today) prefs.getInt(KEY_BONUS_USED, 0).coerceAtLeast(0) else 0
        return (DAILY_BONUS_LIMIT - used).coerceAtLeast(0)
    }

    fun consumeBonus(today: String = todayDate()): Boolean {
        val savedDate = prefs.getString(KEY_BONUS_DATE, "")
        val used = if (savedDate == today) prefs.getInt(KEY_BONUS_USED, 0).coerceAtLeast(0) else 0
        if (used >= DAILY_BONUS_LIMIT) return false
        prefs.edit()
            .putString(KEY_BONUS_DATE, today)
            .putInt(KEY_BONUS_USED, used + 1)
            .apply()
        return true
    }

    fun recordPasswordUnlock(today: String = todayDate()) {
        val savedDate = prefs.getString(KEY_UNLOCK_DATE, "")
        val count = if (savedDate == today) prefs.getInt(KEY_UNLOCK_COUNT, 0).coerceAtLeast(0) else 0
        prefs.edit()
            .putString(KEY_UNLOCK_DATE, today)
            .putInt(KEY_UNLOCK_COUNT, count + 1)
            .apply()
    }
}
