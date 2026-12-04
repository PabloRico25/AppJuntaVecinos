package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appjuntavecinos.data.model.RecuperarErrores
import com.example.appjuntavecinos.data.model.RecuperarUiState
import com.example.appjuntavecinos.data.remote.mensajeDeError
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.utils.validacion.errorDeClave
import com.example.appjuntavecinos.utils.validacion.errorDeCorreo
import com.example.appjuntavecinos.utils.validacion.errorDeRepetirClave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Recuperación de la clave en dos pasos: 1) pedir el código con el correo, 2) escribir el código y la clave nueva.
// No hay correo real: el servidor, en modo demostración, devuelve el código y la pantalla lo muestra.
class RecuperarViewModel(
    application: Application,
    private val repositorio: JuntaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application))

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun onCorreoChange(valor: String) {
        _estado.update { it.copy(correo = valor, errores = it.errores.copy(correo = null, general = null)) }
    }

    fun onCodigoChange(valor: String) {
        _estado.update { it.copy(codigo = valor, errores = it.errores.copy(codigo = null, general = null)) }
    }

    fun onClaveNuevaChange(valor: String) {
        _estado.update { it.copy(claveNueva = valor, errores = it.errores.copy(claveNueva = null, general = null)) }
    }

    fun onRepetirClaveChange(valor: String) {
        _estado.update { it.copy(repetirClave = valor, errores = it.errores.copy(repetirClave = null, general = null)) }
    }

    // Paso 1
    fun pedirCodigo() {
        val error = errorDeCorreo(_estado.value.correo)
        _estado.update { it.copy(errores = it.errores.copy(correo = error)) }
        if (error != null) return

        viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            try {
                val respuesta = repositorio.recuperarClave(_estado.value.correo)
                _estado.update {
                    it.copy(cargando = false, codigoPedido = true, codigoDemo = respuesta.codigo)
                }
            } catch (e: Exception) {
                mostrarError(e)
            }
        }
    }

    fun validarPaso2(): Boolean {
        val actual = _estado.value
        val nuevosErrores = RecuperarErrores(
            codigo = if (actual.codigo.isBlank()) "Escribe el código" else null,
            claveNueva = errorDeClave(actual.claveNueva),
            repetirClave = errorDeRepetirClave(actual.claveNueva, actual.repetirClave)
        )
        _estado.update { it.copy(errores = nuevosErrores) }
        return nuevosErrores == RecuperarErrores()
    }

    // Paso 2
    fun cambiarClave() {
        if (!validarPaso2()) return

        viewModelScope.launch {
            val actual = _estado.value
            _estado.update { it.copy(cargando = true) }
            try {
                repositorio.restablecerClave(actual.correo, actual.codigo, actual.claveNueva)
                _estado.update { it.copy(cargando = false, listo = true) }
            } catch (e: Exception) {
                mostrarError(e)
            }
        }
    }

    // Volver a empezar (por ejemplo, si el correo estaba mal escrito)
    fun reiniciar() {
        _estado.value = RecuperarUiState()
    }

    // mensajeDeError ya distingue el tipo de error: el mensaje del servidor, sin conexión o uno inesperado.
    private fun mostrarError(e: Throwable) {
        _estado.update {
            it.copy(cargando = false, errores = it.errores.copy(general = mensajeDeError(e)))
        }
    }
}
