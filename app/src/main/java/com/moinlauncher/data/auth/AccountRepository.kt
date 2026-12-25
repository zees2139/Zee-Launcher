package com.moinlauncher.data.auth

import android.content.Context
import com.moinlauncher.data.model.Account
import com.moinlauncher.data.model.AccountType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class AccountRepository(context: Context) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val storageFile = File(context.filesDir, "accounts.json")

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _activeAccountId = MutableStateFlow<String?>(null)
    val activeAccountId: StateFlow<String?> = _activeAccountId.asStateFlow()

    init {
        load()
    }

    fun addOfflineAccount(username: String): Account {
        val cleanName = username.trim().take(16).ifEmpty { "Player" }
        val offlineUuid = UUID.nameUUIDFromBytes("OfflinePlayer:$cleanName".toByteArray()).toString()
        val account = Account(
            id = UUID.randomUUID().toString(),
            username = cleanName,
            uuid = offlineUuid,
            type = AccountType.OFFLINE,
            accessToken = "0"
        )
        _accounts.value = _accounts.value + account
        if (_activeAccountId.value == null) _activeAccountId.value = account.id
        save()
        return account
    }

    fun addOrUpdateMicrosoftAccount(account: Account) {
        val existing = _accounts.value.filterNot { it.uuid == account.uuid && it.type == AccountType.MICROSOFT }
        _accounts.value = existing + account
        _activeAccountId.value = account.id
        save()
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

    fun getActiveAccount(): Account? =
        _accounts.value.find { it.id == _activeAccountId.value }

    private fun load() {
        if (!storageFile.exists()) return
        runCatching {
            val list = json.decodeFromString<List<Account>>(storageFile.readText())
            _accounts.value = list
            _activeAccountId.value = list.firstOrNull()?.id
        }
    }

    private fun save() {
        storageFile.writeText(json.encodeToString(_accounts.value))
    }
}
