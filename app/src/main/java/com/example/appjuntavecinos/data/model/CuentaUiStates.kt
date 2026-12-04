package com.example.appjuntavecinos.data.model

// Registro de una cuenta nueva
data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val repetirClave: String = "",
    val errores: RegistroErrores = RegistroErrores(),
    val cargando: Boolean = false
)

data class RegistroErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val repetirClave: String? = null,
    val general: String? = null
)

// Edición del perfil de la persona con la sesión abierta
data class PerfilUiState(
    val nombre: String = "",
    val correo: String = "",
    val errores: PerfilErrores = PerfilErrores(),
    val cargando: Boolean = false,
    val guardado: Boolean = false
)

data class PerfilErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val general: String? = null
)

// Recuperación de clave: primero se pide el código y después se escribe junto con la clave nueva
data class RecuperarUiState(
    val correo: String = "",
    val codigo: String = "",
    val claveNueva: String = "",
    val repetirClave: String = "",
    val codigoPedido: Boolean = false,
    // Solo en modo demostración: el servidor devuelve el código porque no envía correos
    val codigoDemo: String? = null,
    val errores: RecuperarErrores = RecuperarErrores(),
    val cargando: Boolean = false,
    val listo: Boolean = false
)

data class RecuperarErrores(
    val correo: String? = null,
    val codigo: String? = null,
    val claveNueva: String? = null,
    val repetirClave: String? = null,
    val general: String? = null
)
