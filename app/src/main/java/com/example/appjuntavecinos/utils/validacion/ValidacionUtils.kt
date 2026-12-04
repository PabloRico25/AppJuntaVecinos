package com.example.appjuntavecinos.utils.validacion

// Un correo tiene la forma nombre@dominio.extensión. Está en utils/ y no en el ViewModel para poder
// probarlo sin Android.
private val FORMA_DE_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

fun correoEsValido(correo: String): Boolean {
    return FORMA_DE_CORREO.matches(correo)
}

// Cada función devuelve el mensaje de error de un campo, o null si el campo está bien. Así el registro, el
// perfil y la recuperación de clave dicen lo mismo, y se pueden probar sin Android.
fun errorDeNombre(nombre: String): String? = when {
    nombre.isBlank() -> "Escribe tu nombre"
    nombre.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
    nombre.trim().length > 60 -> "El nombre no puede pasar de 60 caracteres"
    else -> null
}

fun errorDeCorreo(correo: String): String? = when {
    correo.isBlank() -> "Escribe tu correo"
    !correoEsValido(correo.trim()) -> "Escribe un correo válido"
    else -> null
}

fun errorDeClave(clave: String): String? = when {
    clave.isBlank() -> "Escribe tu clave"
    clave.length < 4 -> "La clave debe tener al menos 4 caracteres"
    else -> null
}

fun errorDeRepetirClave(clave: String, repetida: String): String? = when {
    repetida.isBlank() -> "Repite tu clave"
    repetida != clave -> "Las claves no coinciden"
    else -> null
}
