package com.example.myapplication.data.local

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import android.util.Base64

object SeguridadLocal {
    fun generarSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun generarHash(contrasena: String, salt: String): String {
        val saltBytes = Base64.decode(salt, Base64.NO_WRAP)
        val spec = PBEKeySpec(contrasena.toCharArray(), saltBytes, 120_000, 256)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun verificar(contrasena: String, usuario: UsuarioEntity): Boolean {
        val calculado = Base64.decode(generarHash(contrasena, usuario.salt), Base64.NO_WRAP)
        val almacenado = Base64.decode(usuario.hashContrasena, Base64.NO_WRAP)
        return MessageDigest.isEqual(calculado, almacenado)
    }
}
