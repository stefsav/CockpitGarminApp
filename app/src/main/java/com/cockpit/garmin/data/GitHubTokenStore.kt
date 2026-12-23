package com.cockpit.garmin.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class GitHubTokenStore(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "cockpit_github_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun savePat(token: String) {
        prefs.edit().putString(KEY_PAT, token.trim()).apply()
    }

    fun getPat(): String? = prefs.getString(KEY_PAT, null)?.takeIf { it.isNotBlank() }

    fun clearPat() {
        prefs.edit().remove(KEY_PAT).apply()
    }

    companion object {
        private const val KEY_PAT = "github_fine_grained_pat"
    }
}
