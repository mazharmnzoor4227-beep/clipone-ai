package com.clipone.app.data.keys

import android.content.Context
import android.util.Base64
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Keys never leave the device except to their own provider when testing a key
 * or running a job. Never logged, never synced, never uploaded anywhere else.
 */
class KeyVault(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "clipone_keys",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private fun mask(key: String): String {
        if (key.length <= 8) return "****"
        return key.take(4) + "****" + key.takeLast(4)
    }

    data class Entry(val id: String, val provider: String, val masked: String, val status: String)

    fun all(): List<Entry> {
        val out = mutableListOf<Entry>()
        for ((k, v) in prefs.all) {
            if (!k.startsWith("key_")) continue
            val id = k.removePrefix("key_")
            val rawStr = v as? String ?: continue
            val provider = prefs.getString("prov_$id", ProviderDetector.detect(rawStr)) ?: "?"
            val status = prefs.getString("status_$id", "Unknown") ?: "Unknown"
            val raw = try { String(Base64.decode(rawStr, Base64.NO_WRAP), Charsets.UTF_8) } catch (e: Exception) { rawStr }
            out.add(Entry(id, provider, mask(raw), status))
        }
        return out
    }

    fun add(key: String): Entry {
        val id = "k" + System.currentTimeMillis().toString(36)
        prefs.edit()
            .putString("key_$id", Base64.encodeToString(key.toByteArray(), Base64.NO_WRAP))
            .putString("prov_$id", ProviderDetector.detect(key))
            .putString("status_$id", "Saved")
            .apply()
        return Entry(id, ProviderDetector.detect(key), mask(key), "Saved")
    }

    fun rawKey(id: String): String? {
        val v = prefs.getString("key_$id", null) ?: return null
        return try { String(Base64.decode(v, Base64.NO_WRAP), Charsets.UTF_8) } catch (e: Exception) {
            Log.w("KeyVault", "decode failed"); null
        }
    }

    fun setStatus(id: String, status: String) {
        prefs.edit().putString("status_$id", status).apply()
    }

    fun delete(id: String) {
        prefs.edit()
            .remove("key_$id").remove("prov_$id").remove("status_$id").apply()
    }
}
