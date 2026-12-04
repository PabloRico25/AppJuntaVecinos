package com.example.appjuntavecinos.data.model

// Lo que la app envía para crear una cuenta. El servidor siempre crea un VECINO.
data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val clave: String
)

// Perfil: solo se pueden cambiar el nombre y el correo.
data class PerfilRequest(
    val nombre: String,
    val correo: String
)

// Recuperación de clave, paso 1: pedir un código para un correo.
data class RecuperarRequest(
    val correo: String
)

// "codigo" solo viene lleno si el servidor está en modo demostración (no hay correo real).
data class RecuperarResponse(
    val mensaje: String,
    val codigo: String? = null
)

// Recuperación de clave, paso 2: el código recibido y la clave nueva.
data class RestablecerRequest(
    val correo: String,
    val codigo: String,
    val claveNueva: String
)
