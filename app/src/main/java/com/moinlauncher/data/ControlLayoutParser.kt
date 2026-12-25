package com.moinlauncher.data.controls

import com.moinlauncher.data.model.ControlButton
import com.moinlauncher.data.model.ControlFormat
import com.moinlauncher.data.model.ControlLayout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

/**
 * Parses both Legacy (PojavLauncher) control JSONs and Zalith 2-style control JSONs
 * into MoinLauncher's unified [ControlLayout] model for offline use.
 */
object ControlLayoutParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(name: String, rawJson: String): ControlLayout {
        val root = json.parseToJsonElement(rawJson).jsonObject
        return when {
            isZalith2(root) -> parseZalith2(name, root, rawJson)
            isLegacyPojav(root) -> parseLegacyPojav(name, root, rawJson)
            else -> ControlLayout(name, ControlFormat.UNKNOWN, emptyList(), rawJson)
        }
    }

    private fun isZalith2(root: JsonObject): Boolean =
        root.containsKey("editorVersion") ||
            root.containsKey("buttonStyles") ||
            (root.containsKey("controls") && root["controls"] is JsonArray)

    private fun isLegacyPojav(root: JsonObject): Boolean =
        root.containsKey("mControlDataList") ||
            root.containsKey("mControlDrawerDataList")

    private fun parseLegacyPojav(name: String, root: JsonObject, rawJson: String): ControlLayout {
        val list = root["mControlDataList"]?.jsonArray ?: JsonArray(emptyList())
        val buttons = list.mapIndexed { idx, elem ->
            val obj = elem.jsonObject
            ControlButton(
                id = "legacy_$idx",
                label = obj["name"]?.jsonPrimitive?.contentOrNull ?: "BTN",
                x = obj["dynamicX"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull() ?: 0.1f,
                y = obj["dynamicY"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull() ?: 0.1f,
                width = obj["width"]?.jsonPrimitive?.floatOrNull ?: 56f,
                height = obj["height"]?.jsonPrimitive?.floatOrNull ?: 56f,
                keycodes = obj["keycodes"]?.jsonArray?.mapNotNull { it.jsonPrimitive.intOrNull } ?: emptyList(),
                isToggle = obj["isToggle"]?.jsonPrimitive?.contentOrNull == "true",
                opacity = obj["opacity"]?.jsonPrimitive?.floatOrNull ?: 0.85f
            )
        }
        return ControlLayout(name, ControlFormat.LEGACY_POJAV, buttons, rawJson)
    }

    private fun parseZalith2(name: String, root: JsonObject, rawJson: String): ControlLayout {
        val controls = root["controls"]?.jsonArray ?: JsonArray(emptyList())
        val buttons = controls.mapIndexed { idx, elem ->
            val obj = elem.jsonObject
            val pos = obj["position"]?.jsonObject
            val size = obj["size"]?.jsonObject
            ControlButton(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString(),
                label = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Z$idx",
                x = pos?.get("x")?.jsonPrimitive?.floatOrNull ?: 0.1f,
                y = pos?.get("y")?.jsonPrimitive?.floatOrNull ?: 0.1f,
                width = size?.get("width")?.jsonPrimitive?.floatOrNull ?: 64f,
                height = size?.get("height")?.jsonPrimitive?.floatOrNull ?: 64f,
                keycodes = obj["keycodes"]?.jsonArray?.mapNotNull { it.jsonPrimitive.intOrNull } ?: emptyList(),
                isToggle = obj["toggleable"]?.jsonPrimitive?.contentOrNull == "true",
                opacity = obj["opacity"]?.jsonPrimitive?.floatOrNull ?: 0.85f
            )
        }
        return ControlLayout(name, ControlFormat.ZALITH_2, buttons, rawJson)
    }
}
