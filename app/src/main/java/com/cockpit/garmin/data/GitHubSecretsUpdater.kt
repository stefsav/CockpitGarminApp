package com.cockpit.garmin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Base64

class GitHubSecretsUpdater(
    private val tokenStore: GitHubTokenStore
) {
    suspend fun updateGarminTokenSecret(
        repos: List<String>,
        secretName: String,
        secretValue: String
    ): Map<String, Result<Unit>> = withContext(Dispatchers.IO) {
        val pat = tokenStore.getPat()?.trim()
        if (pat.isNullOrEmpty()) {
            return@withContext repos.associateWith {
                Result.failure(IllegalStateException("PAT GitHub manquant"))
            }
        }

        repos.associateWith { repo ->
            runCatching {
                val (keyId, publicKeyB64) = fetchRepoPublicKey(repo, pat)
                val encryptedValue = sealSecretForGitHub(publicKeyB64, secretValue)
                putRepoSecret(repo, secretName, encryptedValue, keyId, pat)
            }
        }
    }

    private fun fetchRepoPublicKey(repo: String, pat: String): Pair<String, String> {
        val url = URL("https://api.github.com/repos/$repo/actions/secrets/public-key")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Authorization", "Bearer $pat")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            error("Public key HTTP $code: $body")
        }
        val json = JSONObject(body)
        return json.getString("key_id") to json.getString("key")
    }

    private fun putRepoSecret(
        repo: String,
        secretName: String,
        encryptedValue: String,
        keyId: String,
        pat: String
    ) {
        val url = URL("https://api.github.com/repos/$repo/actions/secrets/$secretName")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Authorization", "Bearer $pat")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        val payload = JSONObject().apply {
            put("encrypted_value", encryptedValue)
            put("key_id", keyId)
        }.toString().toByteArray(StandardCharsets.UTF_8)

        conn.outputStream.use { it.write(payload) }
        val code = conn.responseCode
        val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            error("PUT secret HTTP $code: $resp")
        }
    }

    private fun sealSecretForGitHub(publicKeyBase64: String, secretValue: String): String {
        val pubKeyBytes = Base64.getDecoder().decode(publicKeyBase64.trim())
        // TODO: brancher ici le chiffrement libsodium sealed box (Curve25519 + XSalsa20-Poly1305)
        // selon la librairie présente dans ton app/build.gradle.kts.
        val _unused = secretValue.toByteArray(StandardCharsets.UTF_8)
        error("Chiffrement libsodium sealed box à brancher (clé ${pubKeyBytes.size} octets)")
    }
}
