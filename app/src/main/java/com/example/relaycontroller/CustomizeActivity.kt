package com.example.relaycontroller

import android.content.DialogInterface
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.*
import com.example.relaycontroller.model.*
import com.google.android.material.bottomnavigation.BottomNavigationView

class CustomizeActivity : AppCompatActivity() {

    private lateinit var adapter: RelayConfigAdapter
    private val relayConfigs = mutableListOf<RelayConfig>()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme before setContentView
        ThemeManager.applyTo(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customize)

        // Reload latest configs
        val prefs = getSharedPreferences("freshtac_config", MODE_PRIVATE)
        relayConfigs.clear()
        for (i in 0 until 6) {
            val jsonKey = "relay_$i"
            val json = prefs.getString(jsonKey, null)
            val config = if (json != null) {
                parseRelayConfig(json, i)
            } else {
                RelayConfig.defaults()[i]
            }
            relayConfigs.add(config)
        }

        setupRecyclerView()
        setupBottomNav()
        applyThemeColors()
    }

    private fun applyThemeColors() {
        val accent = ThemeManager.accentColor(this)
        findViewById<TextView>(R.id.txtBrand).setTextColor(accent)
    }

    private fun setupRecyclerView() {
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RelayConfigAdapter(relayConfigs, this::onRelayConfigChanged)
        recyclerView.adapter = adapter
    }

    private fun setupBottomNav() {
        val nav = findViewById<BottomNavigationView>(R.id.bottomNav)
        nav.setSelectedItemId(R.id.nav_customize)
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_control -> {
                    finish()
                    true
                }
                R.id.nav_customize -> true
                R.id.nav_circle -> {
                    Toast.makeText(this, "Circle view coming soon", Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }

        // Theme selector button in top bar
        findViewById<TextView>(R.id.btnTheme).setOnClickListener {
            showThemeSelector()
        }
    }

    private fun showThemeSelector() {
        val themeNames = AppTheme.values().map { it.name }
        AlertDialog.Builder(this)
            .setTitle("Select Theme")
            .setItems(themeNames.toTypedArray()) { _, which ->
                val selected = AppTheme.values()[which]
                ThemeManager.saveTheme(this, selected)
                Toast.makeText(this, "Theme: ${selected.name}", Toast.LENGTH_SHORT).show()
                recreate()
            }
            .setNegativeButton("Cancel") { _, _ -> }
            .show()
    }

    private fun onRelayConfigChanged(updated: RelayConfig) {
        // Save to SharedPreferences
        val prefs = getSharedPreferences("freshtac_config", MODE_PRIVATE)
        val editor = prefs.edit()
        editor.putString("relay_${updated.relayIndex}", updated.toJson())
        editor.apply()

        // Update in-memory list
        val index = relayConfigs.indexOfFirst { it.relayIndex == updated.relayIndex }
        if (index >= 0) {
            relayConfigs[index] = updated
            adapter.notifyItemChanged(index)
        }
    }

    // ==================== DIALOG HELPERS ====================

    private fun showColorPicker(current: Int, onResult: (Int) -> Unit) {
        val colors = listOf(
            Pair("Green", Color.parseColor("#00FF00")),
            Pair("Cyan", Color.parseColor("#00FFFF")),
            Pair("Magenta", Color.parseColor("#FF00FF")),
            Pair("Yellow", Color.parseColor("#FFFF00")),
            Pair("Orange", Color.parseColor("#FF8800")),
            Pair("Blue", Color.parseColor("#0088FF")),
            Pair("Red", Color.parseColor("#FF4444")),
            Pair("White", Color.parseColor("#FFFFFF"))
        )

        val view = LayoutInflater.from(this).inflate(R.layout.dialog_color_picker, null, false)
        val grid = view.findViewById<GridLayout>(R.id.colorGrid)

        for ((name, color) in colors) {
            val swatch = LayoutInflater.from(this).inflate(R.layout.item_color_swatch, null, false)
            val colorView = swatch.findViewById<View>(R.id.colorView)
            val label = swatch.findViewById<TextView>(R.id.colorLabel)
            colorView.setBackgroundColor(color)
            label.text = name
            if (color == current) {
                colorView.setStrokeWidth(4f)
                colorView.setOutlineAmbientShadowColor(Color.parseColor("#FFFFFF"))
            }
            swatch.setOnClickListener {
                onResult(color)
            }
            grid.addView(swatch)
        }

        AlertDialog.Builder(this)
            .setTitle("Select Button Color")
            .setView(view)
            .setNegativeButton("Cancel") { _, _ -> }
            .show()
    }

    private fun showSingleChoiceDialog(
        title: String,
        items: List<String>,
        current: String,
        onResult: (String) -> Unit
    ) {
        val currentIndex = items.indexOf(current)
        AlertDialog.Builder(this)
            .setTitle(title)
            .setSingleChoiceItems(items.toTypedArray(), currentIndex) { _, which ->
                onResult(items[which])
            }
            .setPositiveButton("OK") { _, _ -> }
            .setNegativeButton("Cancel") { _, _ -> }
            .show()
    }

    private fun parseRelayConfig(json: String, relayIndex: Int): RelayConfig {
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

    // ==================== ADAPTER ====================

    inner class RelayConfigAdapter(
        private val items: List<RelayConfig>,
        private val onChanged: (RelayConfig) -> Unit
    ) : RecyclerView.Adapter<RelayConfigAdapter.ViewHolder>() {

        inner class ViewHolder(val view: View) : RecyclerView.ViewHolder(view) {
            val txtName: TextView = view.findViewById(R.id.txtRelayName)
            val btnColor: View = view.findViewById(R.id.btnColor)
            val txtColor: TextView = view.findViewById(R.id.txtColor)
            val btnTrigger: TextView = view.findViewById(R.id.btnTrigger)
            val btnTap: TextView = view.findViewById(R.id.btnTap)
            val btnHold: TextView = view.findViewById(R.id.btnHold)
            val btnDoubleTap: TextView = view.findViewById(R.id.btnDoubleTap)
            val btnEditName: ImageButton = view.findViewById(R.id.btnEditName)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_relay_config, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val config = items[position]
            holder.txtName.text = config.name
            holder.btnColor.setBackgroundColor(config.color)
            holder.txtColor.text = "#${Integer.toHexString(config.color and 0xFFFFFF).padStart(6, '0')}"
            holder.btnTrigger.text = config.triggerType.name
            holder.btnTap.text = config.tapAction.name
            holder.btnHold.text = config.holdAction.name
            holder.btnDoubleTap.text = config.doubleTapAction.name

            holder.btnColor.setOnClickListener {
                showColorPicker(config.color) { newColor ->
                    val updated = config.copy(color = newColor)
                    onChanged(updated)
                }
            }

            holder.btnTrigger.setOnClickListener {
                showSingleChoiceDialog(
                    "Trigger Type",
                    listOf("TOGGLE", "MOMENTARY", "STROBE"),
                    config.triggerType.name
                ) { newType ->
                    val updated = config.copy(triggerType = TriggerType.valueOf(newType))
                    onChanged(updated)
                }
            }

            holder.btnTap.setOnClickListener {
                showActionDialog("Short Tap Action", config.tapAction.name) { newAction ->
                    val updated = config.copy(tapAction = ButtonAction.valueOf(newAction))
                    onChanged(updated)
                }
            }

            holder.btnHold.setOnClickListener {
                showActionDialog("Long Press Action", config.holdAction.name) { newAction ->
                    val updated = config.copy(holdAction = ButtonAction.valueOf(newAction))
                    onChanged(updated)
                }
            }

            holder.btnDoubleTap.setOnClickListener {
                showActionDialog("Double Tap Action", config.doubleTapAction.name) { newAction ->
                    val updated = config.copy(doubleTapAction = ButtonAction.valueOf(newAction))
                    onChanged(updated)
                }
            }

            holder.btnEditName.setOnClickListener {
                val input = EditText(this@CustomizeActivity)
                input.setText(config.name)
                input.setSelection(input.text.length)
                AlertDialog.Builder(this@CustomizeActivity)
                    .setTitle("Rename Relay ${config.relayIndex + 1}")
                    .setView(input)
                    .setPositiveButton("Save") { _, _ ->
                        val updated = config.copy(name = input.text.toString().takeIf { it.isNotEmpty() } ?: config.name)
                        onChanged(updated)
                    }
                    .setNegativeButton("Cancel") { _, _ -> }
                    .show()
            }
        }

        override fun getItemCount(): Int = items.size
    }

    private fun showActionDialog(title: String, current: String, onResult: (String) -> Unit) {
        val items = listOf(
            "NONE",
            "TOGGLE_SELF",
            "ON_SELF",
            "OFF_SELF",
            "STROBE_SELF",
            "TOGGLE_ALL",
            "ON_ALL",
            "OFF_ALL"
        )
        showSingleChoiceDialog(title, items, current, onResult)
    }

    companion object {
        fun toJson(config: RelayConfig): String {
            return """{
                "name":"${config.name.replace("\"", "\\\"")}",
                "color":"#${Integer.toHexString(config.color and 0xFFFFFF).padStart(6, '0')}",
                "triggerType":"${config.triggerType.name}",
                "tapAction":"${config.tapAction.name}",
                "holdAction":"${config.holdAction.name}",
                "doubleTapAction":"${config.doubleTapAction.name}"
            }""".trimIndent()
        }
    }
}