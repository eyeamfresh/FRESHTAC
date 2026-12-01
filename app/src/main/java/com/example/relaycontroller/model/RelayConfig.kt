package com.example.relaycontroller.model

import android.graphics.Color

/**
 * Trigger type defines how a button behaves when activated.
 */
enum class TriggerType {
    TOGGLE,      // tap toggles on/off
    MOMENTARY,   // press turns on, release turns off
    STROBE       // tap starts rapid flashing, tap again stops
}

/**
 * Action that a gesture (tap/hold/double-tap) can perform.
 */
enum class ButtonAction {
    NONE,
    TOGGLE_SELF,
    ON_SELF,
    OFF_SELF,
    STROBE_SELF,
    TOGGLE_ALL,
    ON_ALL,
    OFF_ALL
}

/**
 * Persisted configuration for a single relay button.
 */
data class RelayConfig(
    val relayIndex: Int,           // 0-5 on the ESP32
    val name: String = "Relay",
    val color: Int = Color.parseColor("#00FF00"),
    val triggerType: TriggerType = TriggerType.TOGGLE,
    val tapAction: ButtonAction = ButtonAction.TOGGLE_SELF,
    val holdAction: ButtonAction = ButtonAction.NONE,
    val doubleTapAction: ButtonAction = ButtonAction.NONE
) {
    fun toContentValues(): MutableMap<String, Any?> {
        return mutableMapOf(
            "relayIndex" to relayIndex,
            "name" to name,
            "color" to color,
            "triggerType" to triggerType.name,
            "tapAction" to tapAction.name,
            "holdAction" to holdAction.name,
            "doubleTapAction" to doubleTapAction.name
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>, relayIndex: Int): RelayConfig {
            return RelayConfig(
                relayIndex = relayIndex,
                name = map["name"]?.toString() ?: "Relay $relayIndex",
                color = (map["color"] as? Int) ?: Color.parseColor("#00FF00"),
                triggerType = TriggerType.valueOf(map["triggerType"]?.toString() ?: "TOGGLE"),
                tapAction = ButtonAction.valueOf(map["tapAction"]?.toString() ?: "TOGGLE_SELF"),
                holdAction = ButtonAction.valueOf(map["holdAction"]?.toString() ?: "NONE"),
                doubleTapAction = ButtonAction.valueOf(map["doubleTapAction"]?.toString() ?: "NONE")
            )
        }

        fun defaults(): List<RelayConfig> {
            val names = listOf("ROOF", "HOOD", "LIGHT 1", "ROCK LIGHTS", "STROBE", "AUX")
            val colors = listOf(
                "#00FF00", "#00FFFF", "#FF00FF", "#FFFF00", "#FF8800", "#0088FF"
            )
            return (0 until 6).map { i ->
                RelayConfig(
                    relayIndex = i,
                    name = names[i],
                    color = Color.parseColor(colors[i]),
                    triggerType = if (i == 4) TriggerType.STROBE else TriggerType.TOGGLE,
                    tapAction = ButtonAction.TOGGLE_SELF
                )
            }
        }
    }
}