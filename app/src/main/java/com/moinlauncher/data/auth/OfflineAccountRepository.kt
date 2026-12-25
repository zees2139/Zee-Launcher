package com.moinlauncher.data.auth

import android.content.Context
import com.moinlauncher.data.model.OfflineAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class OfflineAccountRepository(context: Context) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val storageFile = File(context.filesDir, "offline_accounts.json")

    private val _accounts = MutableStateFlow<List<OfflineAccount>>(emptyList())
    val accounts: StateFlow<List<OfflineAccount>> = _accounts.asStateFlow()

    private val _activeAccountId = MutableStateFlow<String?>(null)
    val activeAccountId: StateFlow<String?> = _activeAccountId.asStateFlow()

    init {
        load()
    }

    fun addAccount(username: String): OfflineAccount {
        val clean = username.trim().take(16).ifEmpty { "Steve" }
        val uuid = UUID.nameUUIDFromBytes("OfflinePlayer:$clean".toByteArray()).toString()
        val account = OfflineAccount(
            id = UUID.randomUUID().toString(),
            username = clean,
            uuid = uuid,
            accessToken = "0"
        )
        _accounts.value = _accounts.value.filterNot { it.username.equals(clean, ignoreCase = true) } + account
        _activeAccountId.value = account.id
        save()
        return account
    }

    fun selectAccount(id: String) {
        _activeAccountId.value = id
    }

    fun removeAccount(id: String) {
        _accounts.value = _accounts.value.filterNot { it.id == id }
        if (_activeAccountId.value == id) {
            _activeAccountId.value = _accounts.value.firstOrNull()?.id
        }
        save()
    }

    fun getActiveAccount(): OfflineAccount? =
        _accounts.value.find { it.id == _activeAccountId.value }

    private fun load() {
        if (!storageFile.exists()) return
        runCatching {
            val loaded = json.decodeFromString<List<OfflineAccount>>(storageFile.readText())
            _accounts.value = loaded
            _activeAccountId.value = loaded.firstOrNull()?.id
        }
    }

    private fun save() {
        storageFile.writeText(json.encodeToString(_accounts.value))
    }
}
