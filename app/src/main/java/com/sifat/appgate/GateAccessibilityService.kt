package com.sifat.appgate

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import kotlin.math.ceil

class GateAccessibilityService : AccessibilityService() {

    private lateinit var prefs: GatePrefs
    private lateinit var overlay: OverlayController
    private val handler = Handler(Looper.getMainLooper())

    private var activeTimedPkg: String? = null
    private var timedEndElapsedMs: Long = 0L
    private var pendingLeaveRunnable: Runnable? = null

    private var cachedImePackages: Set<String> = emptySet()
    private var lastImeRefreshMs: Long = 0L
    private var cachedLauncherPackages: Set<String> = emptySet()
    private var lastLauncherRefreshMs: Long = 0L
    @Volatile
    private var cachedGatedPackages: Set<String> = emptySet()

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == GatePrefs.KEY_GATED_PACKAGES) {
            cachedGatedPackages = prefs.getGatedPackages()
        }
    }

    private val timerTickRunnable = object : Runnable {
        override fun run() {
            val pkg = activeTimedPkg ?: return
            val remainingMs = timedEndElapsedMs - SystemClock.elapsedRealtime()
            if (remainingMs <= 0L) {
                expireTimedSession(pkg)
                return
            }
            val remainingSec = ceil(remainingMs / 1000.0).toInt()
            overlay.updateTimerPill(remainingSec)
            handler.postDelayed(this, 500L)
        }
    }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                overlay.dismissChallenge()
                overlay.dismissDurationPicker()
                val pkg = activeTimedPkg
                if (pkg != null && SystemClock.elapsedRealtime() >= timedEndElapsedMs) {
                    expireTimedSession(pkg)
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = GatePrefs(this)
        cachedGatedPackages = prefs.getGatedPackages()
        prefs.registerChangeListener(prefsListener)
        overlay = OverlayController(this)
        refreshLaunchers()
        refreshImes()
        registerReceiver(
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            Context.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg.isBlank()) return

        if (isIgnoredPackage(pkg)) return

        // User is inside the active timed app — keep session alive unless expired while screen was off
        if (pkg == activeTimedPkg) {
            if (SystemClock.elapsedRealtime() >= timedEndElapsedMs) {
                expireTimedSession(pkg)
                return
            }
            cancelPendingLeave()
            return
        }

        // User switched to another non-system app
        if (activeTimedPkg != null) {
            scheduleTimedLeave()
        }

        if (!cachedGatedPackages.contains(pkg)) return
        if (overlay.isAnyModalShowing()) return

        val bonusRemaining = prefs.getBonusRemaining()
        val challenge = ChallengeEngine.generateChallenge()

        overlay.showChallenge(
            challenge = challenge,
            bonusRemaining = bonusRemaining,
            onOpen = {
                overlay.showDurationPicker(
                    defaultMinutes = ChallengeEngine.DEFAULT_DURATION_MINUTES,
                    onStart = { selectedMinutes ->
                        cancelPendingLeave()
                        prefs.recordPasswordUnlock()
                        startTimedSession(pkg, selectedMinutes * 60_000L)
                    },
                    onCancel = {
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    },
                )
            },
            onBonus = {
                if (prefs.consumeBonus()) {
                    cancelPendingLeave()
                    startTimedSession(pkg, GatePrefs.BONUS_DURATION_MS)
                } else {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
            },
            onCancel = {
                performGlobalAction(GLOBAL_ACTION_HOME)
            },
        )
    }

    override fun onInterrupt() {
        overlay.dismissChallenge()
        overlay.dismissDurationPicker()
        stopTimedSession()
    }

    override fun onDestroy() {
        try {
            prefs.unregisterChangeListener(prefsListener)
        } catch (_e: Exception) {
        }
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_e: Exception) {
        }
        cancelPendingLeave()
        overlay.dismissChallenge()
        overlay.dismissDurationPicker()
        stopTimedSession()
        super.onDestroy()
    }

    private fun startTimedSession(pkg: String, durationMs: Long) {
        stopTimedSession()
        activeTimedPkg = pkg
        timedEndElapsedMs = SystemClock.elapsedRealtime() + durationMs
        overlay.showTimerPill((durationMs / 1000L).toInt())
        handler.postDelayed(timerTickRunnable, 500L)
    }

    private fun stopTimedSession() {
        handler.removeCallbacks(timerTickRunnable)
        cancelPendingLeave()
        activeTimedPkg = null
        timedEndElapsedMs = 0L
        overlay.hideTimerPill()
    }

    private fun expireTimedSession(expectedPkg: String) {
        if (activeTimedPkg != expectedPkg) return
        stopTimedSession()
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun scheduleTimedLeave() {
        if (activeTimedPkg == null || pendingLeaveRunnable != null) return
        val r = Runnable {
            pendingLeaveRunnable = null
            stopTimedSession()
        }
        pendingLeaveRunnable = r
        handler.postDelayed(r, 3000L)
    }

    private fun cancelPendingLeave() {
        pendingLeaveRunnable?.let {
            handler.removeCallbacks(it)
            pendingLeaveRunnable = null
        }
    }

    private fun isIgnoredPackage(pkg: String): Boolean {
        if (pkg == packageName || pkg == "com.android.systemui") return true
        val now = SystemClock.elapsedRealtime()
        if (now - lastImeRefreshMs > 30_000L) refreshImes()
        if (now - lastLauncherRefreshMs > 60_000L) refreshLaunchers()
        if (cachedImePackages.contains(pkg)) return true
        if (cachedLauncherPackages.contains(pkg)) {
            if (activeTimedPkg != null) scheduleTimedLeave()
            return true
        }
        return false
    }

    private fun refreshImes() {
        lastImeRefreshMs = SystemClock.elapsedRealtime()
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            cachedImePackages = imm.enabledInputMethodList.mapNotNull { it.packageName }.toSet()
        } catch (_e: Exception) {
        }
    }

    private fun refreshLaunchers() {
        lastLauncherRefreshMs = SystemClock.elapsedRealtime()
        try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            cachedLauncherPackages = resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
        } catch (_e: Exception) {
        }
    }
}
