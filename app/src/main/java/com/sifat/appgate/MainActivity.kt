package com.sifat.appgate

import android.app.Dialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Window
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: GatePrefs
    private lateinit var previewOverlay: OverlayController
    private lateinit var adapter: AppListAdapter
    private val appLoaderExecutor = Executors.newSingleThreadExecutor()

    private lateinit var bonusStatusText: TextView
    private lateinit var setupBanner: LinearLayout
    private lateinit var accessibilityRow: LinearLayout
    private lateinit var overlayRow: LinearLayout
    private lateinit var batteryRow: LinearLayout
    private lateinit var emptyText: TextView
    private lateinit var searchInput: EditText

    private var allApps: List<AppEntry> = emptyList()
    private var disclosureDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        prefs = GatePrefs(this)
        previewOverlay = OverlayController(this)

        val rootContainer = findViewById<LinearLayout>(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val padH = (18 * resources.displayMetrics.density).toInt()
            v.setPadding(padH, bars.top, padH, bars.bottom)
            insets
        }

        bonusStatusText = findViewById(R.id.bonusStatusText)
        setupBanner = findViewById(R.id.setupBanner)
        accessibilityRow = findViewById(R.id.accessibilityRow)
        overlayRow = findViewById(R.id.overlayRow)
        batteryRow = findViewById(R.id.batteryRow)
        emptyText = findViewById(R.id.emptyText)
        searchInput = findViewById(R.id.searchInput)

        findViewById<TextView>(R.id.enableAccessibilityBtn).setOnClickListener {
            showAccessibilityDisclosure()
        }
        findViewById<TextView>(R.id.enableOverlayBtn).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            )
            startActivity(intent)
        }
        findViewById<TextView>(R.id.enableBatteryBtn).setOnClickListener {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }

        findViewById<TextView>(R.id.previewBtn).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, R.string.overlay_required_toast, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (previewOverlay.isAnyModalShowing()) return@setOnClickListener
            previewOverlay.showChallenge(
                challenge = ChallengeEngine.generateChallenge(),
                bonusRemaining = prefs.getBonusRemaining(),
                onOpen = {
                    previewOverlay.showDurationPicker(
                        defaultMinutes = ChallengeEngine.DEFAULT_DURATION_MINUTES,
                        onStart = {},
                        onCancel = {},
                    )
                },
                onBonus = {},
                onCancel = {},
            )
        }

        val recycler = findViewById<RecyclerView>(R.id.appsRecycler)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = AppListAdapter { entry, checked ->
            prefs.setAppGated(entry.packageName, checked)
        }
        recycler.adapter = adapter

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterApps(s?.toString().orEmpty())
            }
        })

        loadInstalledAppsAsync()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onDestroy() {
        appLoaderExecutor.shutdownNow()
        disclosureDialog?.dismiss()
        disclosureDialog = null
        previewOverlay.dismissChallenge()
        previewOverlay.dismissDurationPicker()
        super.onDestroy()
    }

    private fun showAccessibilityDisclosure() {
        disclosureDialog?.dismiss()
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.overlay_disclosure)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88f).toInt(),
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        dialog.findViewById<TextView>(R.id.disclosureDeclineBtn).setOnClickListener {
            dialog.dismiss()
        }
        dialog.findViewById<TextView>(R.id.disclosureContinueBtn).setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        disclosureDialog = dialog
        dialog.show()
    }

    private fun refreshStatus() {
        val remaining = prefs.getBonusRemaining()
        bonusStatusText.text = "3m · $remaining/${GatePrefs.DAILY_BONUS_LIMIT}"

        val hasAccessibility = isAccessibilityEnabled()
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasBatteryIgnored = isBatteryOptimizationIgnored()

        accessibilityRow.visibility = if (hasAccessibility) View.GONE else View.VISIBLE
        overlayRow.visibility = if (hasOverlay) View.GONE else View.VISIBLE
        val showBattery = (!hasAccessibility || !hasOverlay) && !hasBatteryIgnored
        batteryRow.visibility = if (showBattery) View.VISIBLE else View.GONE

        setupBanner.visibility = if (!hasAccessibility || !hasOverlay) View.VISIBLE else View.GONE
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this, GateAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    private fun isBatteryOptimizationIgnored(): Boolean {
        return try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(packageName)
        } catch (_e: Exception) {
            true
        }
    }

    private fun loadInstalledAppsAsync() {
        appLoaderExecutor.execute {
            val pm = packageManager
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val launchers = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()

            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            val gated = prefs.getGatedPackages()

            val seen = HashSet<String>()
            val list = ArrayList<AppEntry>()
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == packageName || launchers.contains(pkg) || !seen.add(pkg)) continue
                val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                val icon = ri.loadIcon(pm)
                list.add(AppEntry(pkg, label, icon, gated.contains(pkg)))
            }

            val sorted = list.sortedWith(
                compareByDescending<AppEntry> { it.isGated }.thenBy { it.label.lowercase() },
            )
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    allApps = sorted
                    filterApps(searchInput.text?.toString().orEmpty())
                }
            }
        }
    }

    private fun filterApps(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            allApps
        } else {
            allApps.filter { it.label.lowercase().contains(q) }
        }
        emptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(filtered)
    }
}
