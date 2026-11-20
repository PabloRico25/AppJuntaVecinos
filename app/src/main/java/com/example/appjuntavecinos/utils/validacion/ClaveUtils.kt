package com.example.appjuntavecinos.utils.validacion

import java.security.MessageDigest

// No visto en clase (lo integramos con permiso del docente): MessageDigest, una clase de Java que ya viene en
// Android, convierte la clave en un hash SHA-256, que no se puede deshacer. Los bytes se pasan a hexadecimal.
fun hashClave(clave: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(clave.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}