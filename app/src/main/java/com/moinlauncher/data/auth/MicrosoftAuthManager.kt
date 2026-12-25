package com.moinlauncher.data.auth

import com.moinlauncher.data.model.Account
import com.moinlauncher.data.model.AccountType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

/**
 * Implements the Microsoft OAuth2 Device Code flow -> Xbox Live -> XSTS -> Minecraft Services.
 * Register your own Azure AD App Client ID for production builds.
 */
class MicrosoftAuthManager(
    private val clientId: String = "YOUR_AZURE_CLIENT_ID",
    private val httpClient: OkHttpClient = OkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    data class DeviceCodeResponse(
        val userCode: String,
        val deviceCode: String,
        val verificationUri: String,
        val intervalSec: Int
    )

    suspend fun requestDeviceCode(): DeviceCodeResponse = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("client_id", clientId)
            .add("scope", "XboxLive.signin offline_access")
            .build()
        val req = Request.Builder()
            .url("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode")
            .post(body)
            .build()
        httpClient.newCall(req).execute().use { res ->
            val obj = json.parseToJsonElement(res.body!!.string()).jsonObject
            DeviceCodeResponse(
                userCode = obj["user_code"]!!.jsonPrimitive.content,
                deviceCode = obj["device_code"]!!.jsonPrimitive.content,
                verificationUri = obj["verification_uri"]!!.jsonPrimitive.content,
                intervalSec = obj["interval"]?.jsonPrimitive?.content?.toIntOrNull() ?: 5
            )
        }
    }

    suspend fun completeLoginWithMsaToken(msaAccessToken: String, refreshToken: String?): Account =
        withContext(Dispatchers.IO) {
            // 1. Xbox Live Auth
            val xblPayload = buildJsonObject {
                put("Properties", buildJsonObject {
                    put("AuthMethod", JsonPrimitive("RPS"))
                    put("SiteName", JsonPrimitive("user.auth.xboxlive.com"))
                    put("RpsTicket", JsonPrimitive("d=$msaAccessToken"))
                })
                put("RelyingParty", JsonPrimitive("http://auth.xboxlive.com"))
                put("TokenType", JsonPrimitive("JWT"))
            }
            val xblObj = postJson("https://user.auth.xboxlive.com/user/authenticate", xblPayload)
            val xblToken = xblObj["Token"]!!.jsonPrimitive.content
            val userHash = xblObj["DisplayClaims"]!!.jsonObject["xui"]!!.jsonArray[0]
                .jsonObject["uhs"]!!.jsonPrimitive.content

            // 2. XSTS Token
            val xstsPayload = buildJsonObject {
                put("Properties", buildJsonObject {
                    put("SandboxId", JsonPrimitive("RETAIL"))
                    put("UserTokens", JsonArray(listOf(JsonPrimitive(xblToken))))
                })
                put("RelyingParty", JsonPrimitive("rp://api.minecraftservices.com/"))
                put("TokenType", JsonPrimitive("JWT"))
            }
            val xstsObj = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsPayload)
            val xstsToken = xstsObj["Token"]!!.jsonPrimitive.content

            // 3. Minecraft Services Login
            val mcPayload = buildJsonObject {
                put("identityToken", JsonPrimitive("XBL3.0 x=$userHash;$xstsToken"))
            }
            val mcObj = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mcPayload)
            val mcAccessToken = mcObj["access_token"]!!.jsonPrimitive.content
            val expiresIn = mcObj["expires_in"]!!.jsonPrimitive.content.toLong()

            // 4. Fetch Minecraft Profile
            val profileReq = Request.Builder()
                .url("https://api.minecraftservices.com/minecraft/profile")
                .header("Authorization", "Bearer $mcAccessToken")
                .get()
                .build()
            val (uuid, username) = httpClient.newCall(profileReq).execute().use { res ->
                val pObj = json.parseToJsonElement(res.body!!.string()).jsonObject
                pObj["id"]!!.jsonPrimitive.content to pObj["name"]!!.jsonPrimitive.content
            }

            Account(
                id = UUID.randomUUID().toString(),
                username = username,
                uuid = uuid,
                type = AccountType.MICROSOFT,
                accessToken = mcAccessToken,
                refreshToken = refreshToken,
                expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresIn
            )
        }

    private fun postJson(url: String, payload: JsonObject): JsonObject {
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("Accept", "application/json")
            .build()
        return httpClient.newCall(req).execute().use { res ->
            json.parseToJsonElement(res.body!!.string()).jsonObject
        }
    }
}
