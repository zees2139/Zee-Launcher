package com.moinlauncher.data.instances

import android.content.Context
import com.moinlauncher.data.model.GameInstance
import com.moinlauncher.data.model.ModLoaderType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class InstanceRepository(context: Context) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val storageFile = File(context.filesDir, "instances.json")

    private val _instances = MutableStateFlow<List<GameInstance>>(emptyList())
    val instances: StateFlow<List<GameInstance>> = _instances.asStateFlow()

    private val _selectedInstanceId = MutableStateFlow<String?>(null)
    val selectedInstanceId: StateFlow<String?> = _selectedInstanceId.asStateFlow()

    init {
        load()
        if (_instances.value.isEmpty()) {
            createInstance(
                name = "Vanilla 1.21.1",
                minecraftVersion = "1.21.1",
                loaderType = ModLoaderType.VANILLA
            )
        }
    }

    fun createInstance(
        name: String,
        minecraftVersion: String,
        loaderType: ModLoaderType,
        fabricLoaderVersion: String? = null,
        ramMb: Int = 2048,
        renderer: String = "gl4es",
        customJvmArgs: String = "",
        controlLayoutName: String? = null
    ): GameInstance {
        val instance = GameInstance(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "$minecraftVersion (${loaderType.name})" },
            minecraftVersion = minecraftVersion.trim(),
            loaderType = loaderType,
            fabricLoaderVersion = fabricLoaderVersion?.trim()?.ifEmpty { null },
            ramMb = ramMb,
            renderer = renderer,
            customJvmArgs = customJvmArgs,
            controlLayoutName = controlLayoutName
        )
        _instances.value = _instances.value + instance
        _selectedInstanceId.value = instance.id
        save()
        return instance
    }

    fun selectInstance(id: String) {
        _selectedInstanceId.value = id
    }

    fun removeInstance(id: String) {
        _instances.value = _instances.value.filterNot { it.id == id }
        if (_selectedInstanceId.value == id) {
            _selectedInstanceId.value = _instances.value.firstOrNull()?.id
        }
        save()
    }

    private fun load() {
        if (!storageFile.exists()) return
        runCatching {
            val loaded = json.decodeFromString<List<GameInstance>>(storageFile.readText())
            _instances.value = loaded
            _selectedInstanceId.value = loaded.firstOrNull()?.id
        }
    }

    private fun save() {
        storageFile.writeText(json.encodeToString(_instances.value))
    }
}
