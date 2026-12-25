package com.moinlauncher.data.model

import kotlinx.serialization.Serializable

@Serializable
data class OfflineAccount(
    val id: String,
    val username: String,
    val uuid: String,
    val accessToken: String = "0"
)

@Serializable
enum class ModLoaderType {
    VANILLA,
    FABRIC
}

@Serializable
data class GameInstance(
    val id: String,
    val name: String,
    val minecraftVersion: String,
    val loaderType: ModLoaderType = ModLoaderType.VANILLA,
    val fabricLoaderVersion: String? = null,
    val ramMb: Int = 2048,
    val renderer: String = "gl4es",
    val customJvmArgs: String = "",
    val controlLayoutName: String? = null
)

@Serializable
enum class ControlFormat {
    LEGACY_POJAV,
    ZALITH_2,
    UNKNOWN
}

@Serializable
data class ControlButton(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val keycodes: List<Int> = emptyList(),
    val isToggle: Boolean = false,
    val opacity: Float = 0.85f
)

@Serializable
data class ControlLayout(
    val name: String,
    val format: ControlFormat,
    val buttons: List<ControlButton>,
    val rawJson: String
)
