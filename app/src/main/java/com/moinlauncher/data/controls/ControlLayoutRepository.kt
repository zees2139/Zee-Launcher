package com.moinlauncher.data.controls

import android.content.Context
import com.moinlauncher.data.model.ControlLayout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ControlLayoutRepository(context: Context) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val layoutsDir = File(context.filesDir, "controls").apply { mkdirs() }

    private val _layouts = MutableStateFlow<List<ControlLayout>>(emptyList())
    val layouts: StateFlow<List<ControlLayout>> = _layouts.asStateFlow()

    private val _activeLayoutName = MutableStateFlow<String?>(null)
    val activeLayoutName: StateFlow<String?> = _activeLayoutName.asStateFlow()

    init {
        loadAll()
    }

    fun importLayout(name: String, rawJson: String): Result<ControlLayout> = runCatching {
        val parsed = ControlLayoutParser.parse(name, rawJson)
        val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(layoutsDir, "$safeName.json").writeText(json.encodeToString(parsed))
        _layouts.value = _layouts.value.filterNot { it.name == parsed.name } + parsed
        if (_activeLayoutName.value == null) _activeLayoutName.value = parsed.name
        parsed
    }

    fun selectLayout(name: String) {
        _activeLayoutName.value = name
    }

    private fun loadAll() {
        val loaded = layoutsDir.listFiles { f -> f.extension == "json" }?.mapNotNull { file ->
            runCatching { json.decodeFromString<ControlLayout>(file.readText()) }.getOrNull()
        } ?: emptyList()
        _layouts.value = loaded
        _activeLayoutName.value = loaded.firstOrNull()?.name
    }
}
