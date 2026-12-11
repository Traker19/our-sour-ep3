package com.example.myapplication.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.google.gson.Gson
import java.io.File
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Ciphertext only, excluded from backup by noBackupFilesDir. No stored passwords. */
class KeystoreSession(context: Context) : SessionStore {
    private val file = File(context.noBackupFilesDir, "ep3.session")
    private val gson = Gson()
    private val alias = "oursour.ep3.session"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    @Synchronized override fun read(): Session? = try {
        if (file.exists()) gson.fromJson(SessionCipher.decrypt(file.readText(), key()), Session::class.java) else null
    } catch (_: Exception) { clear(); null }
    @Synchronized override fun save(session: Session) {
        val encrypted = SessionCipher.encrypt(gson.toJson(session), key())
        file.writeText(encrypted)
    }
    @Synchronized override fun clear() { if (file.exists()) file.delete() }
}
