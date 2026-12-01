package com.example.relaycontroller

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.example.relaycontroller.model.*
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(Job() + Dispatchers.Default)
    private val TAG = "FRESHTAC"

    // ESP32 configuration
    private var esp32Ip = "192.168.4.1"
    private var isConnected = false
    private var debugMode = false

    // Per-relay configuration (6 relays)
    private val relayConfigs = mutableListOf<RelayConfig>()
    private val relayState = BooleanArray(6) { false }
    private val strobeActive = BooleanArray(6) { false }

    // Card -> relay index mapping
    private val cardToRelay = mutableMapOf<CardView, Int>()
    private val relayToCard = mutableMapOf<Int, CardView>()

    // Gesture detectors per card
    private val gestureDetectors = mutableMapOf<CardView, GestureDetector>()

    // UI references
    private lateinit var txtVoltage: TextView
    private lateinit var txtTemp: TextView
    private lateinit var txtElevation: TextView
    private lateinit var txtConnStatus: TextView
    private lateinit var switchDebug: Switch

    // Telemetry poll job
    private var telemetryJob: Job? = null

    // Strobe jobs per relay
    private val strobeJobs = mutableMapOf<Int, Job>()

    // SharedPreferences keys
    private const val PREFS_CONFIG = "freshtac_config"
    private const val KEY_RELAY_CONFIG_PREFIX = "relay_"

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme BEFORE setContentView
        ThemeManager.applyTo(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        loadRelayConfigs()
        setupRelays()
        setupBottomNav()
        setupDebugSwitch()

        // Initial UI state
        updateConnectionStatus(false)
        applyThemeColors()
    }

    private fun initViews() {
        txtVoltage = findViewById(R.id.txtVoltage)
        txtTemp = findViewById(R.id.txtTemp)
        txtElevation = findViewById(R.id.txtElevation)
        txtConnStatus = findViewById(R.id.txtConnStatus)
        switchDebug = findViewById(R.id.switchDebugMode)
    }

    private fun applyThemeColors() {
        val accent = ThemeManager.accentColor(this)
        // Apply accent to brand text
        findViewById<TextView>(R.id.txtBrand).setTextColor(accent)
        // Apply accent to bottom nav
        findViewById<BottomNavigationView>(R.id.bottomNav).setItemIconTintList(null)
        findViewById<BottomNavigationView>(R.id.bottomNav).setItemTextColor(null)
    }

    private fun loadRelayConfigs() {
        relayConfigs.clear()
        val prefs = getSharedPreferences(PREFS_CONFIG, MODE_PRIVATE)
        for (i in 0 until 6) {
            val jsonKey = "$KEY_RELAY_CONFIG_PREFIX$i"
            val json = prefs.getString(jsonKey, null)
            val config = if (json != null) {
                parseRelayConfig(json, i)
            } else {
                RelayConfig.defaults()[i]
            }
            relayConfigs.add(config)
        }
    }

    private fun parseRelayConfig(json: String, relayIndex: Int): RelayConfig {
        // Simple JSON parsing without Gson
        val get = { key: String ->
            val pattern = "\"$key\"\\s*:\\s*\"?([^\",\}]+)\"?".toRegex()
            pattern.find(json)?.groupValues?.get(1)
        }

        return RelayConfig(
            relayIndex = relayIndex,
            name = get("name") ?: "Relay $relayIndex",
            color = Color.parseColor(get("color") ?: "#00FF00"),
            triggerType = TriggerType.valueOf(get("triggerType") ?: "TOGGLE"),
            tapAction = ButtonAction.valueOf(get("tapAction") ?: "TOGGLE_SELF"),
            holdAction = ButtonAction.valueOf(get("holdAction") ?: "NONE"),
            doubleTapAction = ButtonAction.valueOf(get("doubleTapAction") ?: "NONE")
        )
    }

    private fun saveRelayConfigs() {
        val prefs = getSharedPreferences(PREFS_CONFIG, MODE_PRIVATE)
        val editor = prefs.edit()
        for (i in relayConfigs.indices) {
            editor.putString("$KEY_RELAY_CONFIG_PREFIX$i", relayConfigs[i].toJson())
        }
        editor.apply()
    }

    private fun RelayConfig.toJson(): String {
        return """{
            "name":"${name.replace("\"", "\\\"")}",
            "color":"#${Integer.toHexString(color and 0xFFFFFF).padStart(6, '0')}",
            "triggerType":"${triggerType.name}",
            "tapAction":"${tapAction.name}",
            "holdAction":"${holdAction.name}",
            "doubleTapAction":"${doubleTapAction.name}"
        }""".trimIndent()
    }

    private fun setupRelays() {
        val mappings = mapOf(
            R.id.cardRoof to 0,
            R.id.cardHood to 1,
            R.id.cardLight1 to 2,
            R.id.cardRock to 3,
            R.id.cardStrobe to 4,
            R.id.cardAux to 5
        )

        for ((resId, index) in mappings) {
            val card = findViewById<CardView>(resId)
            val config = relayConfigs.first { it.relayIndex == index }
            cardToRelay[card] = index
            relayToCard[index] = card

            // Apply stored color
            updateCardColor(card, config.color, relayState[index])

            // Setup gesture detector
            val gd = GestureDetector(this, RelayGestureListener(card, index, config))
            gestureDetectors[card] = gd

            card.setOnTouchListener { _, event ->
                gd.onTouchEvent(event)
                true
            }

            card.setOnClickListener {
                // Click is handled by gesture detector for double-tap detection
                // Single tap is detected in onSingleTapUp
            }
        }

        // Navigation arrows
        findViewById<CardView>(R.id.cardLeft).setOnClickListener {
            showToast("Prev page")
        }
        findViewById<CardView>(R.id.cardRight).setOnClickListener {
            showToast("Next page")
        }
    }

    private fun updateCardColor(card: CardView, color: Int, isOn: Boolean) {
        card.setCardBackgroundColor(if (isOn) color else Color.parseColor("#1E1E1E"))
        card.setStrokeWidth(if (isOn) 4f else 1f)
        card.setStrokeColor(
            if (isOn) Color.parseColor("#00FF00") else Color.parseColor("#333333")
        )
        card.setCardElevation(if (isOn) 8f else 2f)

        // Tint children
        tintCardChildren(card, if (isOn) color else Color.parseColor("#FFFFFF"))
    }

    private fun tintCardChildren(view: View, color: Int) {
        when (view) {
            is ImageView -> view.setColorFilter(color)
            is TextView -> view.setTextColor(color)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                tintCardChildren(view.getChildAt(i), color)
            }
        }
    }

    // ==================== GESTURE HANDLING ====================

    private inner class RelayGestureListener(
        private val card: CardView,
        private val relayIndex: Int,
        private val config: RelayConfig
    ) : GestureDetector.SimpleOnGestureListener(),
        GestureDetector.OnDoubleTapListener {

        init {
            setOnDoubleTapListener(this)
        }

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            executeRelayMode(relayIndex)
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            openRelayEditor(relayIndex)
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            turnRelayOff(relayIndex)
            return true
        }

        override fun onDoubleTapEvent(e: MotionEvent): Boolean {
            return false
        }
    }

    private fun executeRelayMode(relayIndex: Int) {
        val config = relayConfigs[relayIndex]

        when (config.triggerType) {
            TriggerType.STROBE -> toggleStrobe(relayIndex)
            TriggerType.MOMENTARY -> {
                relayState[relayIndex] = true
                stopStrobe(relayIndex)
                val card = relayToCard[relayIndex]!!
                updateCardColor(card, config.color, true)
                sendRelayCommand(relayIndex, "on")
                fetchTelemetry()
                // Auto-off after 300ms for momentary feel
                scope.launch {
                    delay(300)
                    withContext(Dispatchers.Main) {
                        relayState[relayIndex] = false
                        updateCardColor(card, config.color, false)
                        sendRelayCommand(relayIndex, "off")
                        fetchTelemetry()
                    }
                }
            }
            TriggerType.TOGGLE -> {
                relayState[relayIndex] = !relayState[relayIndex]
                stopStrobe(relayIndex)
                val card = relayToCard[relayIndex]!!
                updateCardColor(card, config.color, relayState[relayIndex])
                sendRelayCommand(relayIndex, if (relayState[relayIndex]) "on" else "off")
                fetchTelemetry()
            }
        }
    }

    private fun turnRelayOff(relayIndex: Int) {
        relayState[relayIndex] = false
        stopStrobe(relayIndex)
        val config = relayConfigs[relayIndex]
        val card = relayToCard[relayIndex]!!
        updateCardColor(card, config.color, false)
        sendRelayCommand(relayIndex, "off")
        fetchTelemetry()
    }

    private fun openRelayEditor(relayIndex: Int) {
        // Navigate to CustomizeActivity and pre-select this relay
        val intent = Intent(this, CustomizeActivity::class.java)
        intent.putExtra("EDIT_RELAY", relayIndex)
        startActivity(intent)
    }

    private fun toggleRelay(relayIndex: Int) {
        relayState[relayIndex] = !relayState[relayIndex]
        stopStrobe(relayIndex) // stop any strobe when manually toggling
        val config = relayConfigs[relayIndex]
        val card = relayToCard[relayIndex]!!
        updateCardColor(card, config.color, relayState[relayIndex])
        sendRelayCommand(relayIndex, if (relayState[relayIndex]) "on" else "off")
        Log.d(TAG, "Relay $relayIndex toggled to ${relayState[relayIndex]}")
    }

    private fun setRelay(relayIndex: Int, on: Boolean) {
        relayState[relayIndex] = on
        stopStrobe(relayIndex)
        val config = relayConfigs[relayIndex]
        val card = relayToCard[relayIndex]!!
        updateCardColor(card, config.color, on)
        sendRelayCommand(relayIndex, if (on) "on" else "off")
    }

    // ==================== STROBE LOGIC ====================

    private fun toggleStrobe(relayIndex: Int) {
        if (strobeActive[relayIndex]) {
            stopStrobe(relayIndex)
        } else {
            startStrobe(relayIndex)
        }
    }

    private fun startStrobe(relayIndex: Int) {
        stopStrobe(relayIndex)
        strobeActive[relayIndex] = true
        val config = relayConfigs[relayIndex]
        val card = relayToCard[relayIndex]!!

        strobeJobs[relayIndex] = scope.launch {
            var state = false
            while (isActive && strobeActive[relayIndex]) {
                state = !state
                withContext(Dispatchers.Main) {
                    relayState[relayIndex] = state
                    updateCardColor(card, config.color, state)
                    sendRelayCommand(relayIndex, if (state) "on" else "off")
                }
                delay(200) // 5 Hz strobe
            }
            withContext(Dispatchers.Main) {
                strobeActive[relayIndex] = false
                relayState[relayIndex] = false
                updateCardColor(card, config.color, false)
                sendRelayCommand(relayIndex, "off")
            }
        }
    }

    private fun stopStrobe(relayIndex: Int) {
        strobeActive[relayIndex] = false
        strobeJobs[relayIndex]?.cancel()
        strobeJobs.remove(relayIndex)
    }

    // ==================== NETWORK ====================

    private fun sendRelayCommand(relay: Int, action: String) {
        scope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val url = URL("http://$esp32Ip/relay?r=$relay&a=$action")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 3000
                    conn.readTimeout = 3000
                    val code = conn.responseCode
                    conn.disconnect()
                    Log.d(TAG, "Relay $relay $action -> $code")
                } catch (e: Exception) {
                    Log.e(TAG, "Relay command failed", e)
                    withContext(Dispatchers.Main) {
                        if (!debugMode) {
                            updateConnectionStatus(false)
                        }
                    }
                }
            }
        }
    }

    private fun fetchTelemetry() {
        scope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val url = URL("http://$esp32Ip/telemetry")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 3000
                    conn.readTimeout = 3000

                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().readText()
                        conn.disconnect()
                        withContext(Dispatchers.Main) {
                            parseTelemetry(body)
                            updateConnectionStatus(true)
                        }
                    } else {
                        conn.disconnect()
                        withContext(Dispatchers.Main) { updateConnectionStatus(false) }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Telemetry fetch failed", e)
                    withContext(Dispatchers.Main) { updateConnectionStatus(false) }
                }
            }
        }
    }

    private fun parseTelemetry(json: String) {
        try {
            val voltage = extractJsonDouble(json, "voltage")
            val tempC = extractJsonDouble(json, "temp_c")
            val elevationM = extractJsonDouble(json, "elevation_m")

            txtVoltage.text = if (voltage != null) "${voltage.toString().take(4)}V" else "--V"
            txtTemp.text = if (tempC != null) "${tempC.toInt()}°C" else "--°C"
            txtElevation.text = if (elevationM != null) {
                val ft = (elevationM * 3.28084).toInt()
                "$ft ft"
            } else {"-- ft"}
        } catch (e: Exception) {
            Log.e(TAG, "Telemetry parse failed", e)
        }
    }

    private fun extractJsonDouble(json: String, key: String): Double? {
        val pattern = "\"$key\"\\s*:\\s*([-]?[0-9]+\\.?[0-9]*)".toRegex()
        return pattern.find(json)?.groupValues?.get(1)?.toDoubleOrNull()
    }

    private fun startTelemetryPolling(intervalMs: Long = 5000) {
        telemetryJob?.cancel()
        telemetryJob = scope.launch {
            while (isActive) {
                fetchTelemetry()
                delay(intervalMs)
            }
        }
    }

    private fun stopTelemetryPolling() {
        telemetryJob?.cancel()
        telemetryJob = null
    }

    private fun testConnection() {
        scope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val url = URL("http://$esp32Ip/relay?r=0&a=on")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 3000
                    conn.readTimeout = 3000
                    val code = conn.responseCode
                    conn.disconnect()
                    withContext(Dispatchers.Main) {
                        updateConnectionStatus(code == 200 || code == 303)
                        if (code == 200 || code == 303) {
                            showToast("Connected to ESP32 at $esp32Ip")
                            startTelemetryPolling()
                        } else {
                            showToast("ESP32 responded with $code")
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        updateConnectionStatus(false)
                        showToast("Cannot reach ESP32 at $esp32Ip")
                    }
                }
            }
        }
    }

    private fun updateConnectionStatus(connected: Boolean) {
        isConnected = connected
        txtConnStatus.text = if (connected) getString(R.string.connected)
        else getString(R.string.disconnected)
        txtConnStatus.setTextColor(
            if (connected) Color.parseColor("#00FF00")
            else Color.parseColor("#FF4444")
        )
    }

    // ==================== DEBUG MODE ====================

    private fun setupDebugSwitch() {
        switchDebug.setOnCheckedChangeListener { _, isChecked ->
            debugMode = isChecked
            saveDebugPreference(debugMode)
            val overlay = findViewById<FrameLayout>(R.id.debugOverlay)
            overlay.visibility = if (debugMode) View.VISIBLE else View.GONE
            if (debugMode) {
                showIpInputDialog()
            }
        }
    }

    private fun loadDebugPreference() {
        debugMode = getSharedPreferences("freshtac_prefs", MODE_PRIVATE)
            .getBoolean("debug_mode", false)
        switchDebug.isChecked = debugMode
        val overlay = findViewById<FrameLayout>(R.id.debugOverlay)
        overlay.visibility = if (debugMode) View.VISIBLE else View.GONE
        if (debugMode) {
            esp32Ip = getSharedPreferences("freshtac_prefs", MODE_PRIVATE)
                .getString("esp32_ip", "192.168.4.1") ?: "192.168.4.1"
        }
    }

    private fun saveDebugPreference(enabled: Boolean) {
        getSharedPreferences("freshtac_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("debug_mode", enabled)
            .apply()
    }

    private fun saveEsp32Ip(ip: String) {
        getSharedPreferences("freshtac_prefs", MODE_PRIVATE)
            .edit()
            .putString("esp32_ip", ip)
            .apply()
    }

    private fun showIpInputDialog() {
        val input = EditText(this)
        input.setText(esp32Ip)
        input.setSelection(input.text.length)
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT

        AlertDialog.Builder(this)
            .setTitle("ESP32 IP Address")
            .setMessage("Enter the ESP32 Access Point IP (default: 192.168.4.1)")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                esp32Ip = input.text.toString().trim()
                if (esp32Ip.isEmpty()) esp32Ip = "192.168.4.1"
                saveEsp32Ip(esp32Ip)
                showToast("ESP32 IP saved: $esp32Ip")
                testConnection()
            }
            .setNegativeButton("Cancel") { _, _ -> }
            .show()
    }

    // ==================== BOTTOM NAV ====================

    private fun setupBottomNav() {
        val nav = findViewById<BottomNavigationView>(R.id.bottomNav)
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_control -> true
                R.id.nav_customize -> {
                    startCustomizeActivity()
                    true
                }
                R.id.nav_circle -> {
                    showToast("Circle view coming soon")
                    true
                }
                else -> false
            }
        }
    }

    private fun startCustomizeActivity() {
        val intent = Intent(this, CustomizeActivity::class.java)
        startActivity(intent)
    }

    // ==================== THEME SELECTOR (Debug overlay) ====================

    private fun showThemeSelector() {
        val themeNames = AppTheme.values().map { it.name }
        AlertDialog.Builder(this)
            .setTitle("Select Theme")
            .setItems(themeNames.toTypedArray()) { _, which ->
                val selected = AppTheme.values()[which]
                ThemeManager.saveTheme(this, selected)
                showToast("Theme: ${selected.name} - restarting app")
                recreate()
            }
            .setNegativeButton("Cancel") { _, _ -> }
            .show()
    }

    private fun showToast(msg: String) {
        runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
    }

    override fun onResume() {
        super.onResume()
        // Reload configs in case CustomizeActivity changed them
        loadRelayConfigs()
        if (!debugMode && isConnected) {
            startTelemetryPolling()
        }
    }

    override fun onPause() {
        super.onPause()
        stopTelemetryPolling()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTelemetryPolling()
        for (i in 0 until 6) stopStrobe(i)
        scope.cancel()
    }
}