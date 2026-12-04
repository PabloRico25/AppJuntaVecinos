package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appjuntavecinos.data.model.RegistroErrores
import com.example.appjuntavecinos.data.model.RegistroUiState
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.remote.mensajeDeError
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.utils.validacion.errorDeClave
import com.example.appjuntavecinos.utils.validacion.errorDeCorreo
import com.example.appjuntavecinos.utils.validacion.errorDeNombre
import com.example.appjuntavecinos.utils.validacion.errorDeRepetirClave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Crea una cuenta de vecino. Sigue el mismo patrón que LoginViewModel: un estado, un campo por función y
// la validación antes de llamar al servidor.
class RegistroViewModel(
    application: Application,
    private val repositorio: JuntaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application))

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun onNombreChange(valor: String) {
        _estado.update { it.copy(nombre = valor, errores = it.errores.copy(nombre = null, general = null)) }
    }

    fun onCorreoChange(valor: String) {
        _estado.update { it.copy(correo = valor, errores = it.errores.copy(correo = null, general = null)) }
    }

    fun onClaveChange(valor: String) {
        _estado.update { it.copy(clave = valor, errores = it.errores.copy(clave = null, general = null)) }
    }

    fun onRepetirClaveChange(valor: String) {
        _estado.update { it.copy(repetirClave = valor, errores = it.errores.copy(repetirClave = null, general = null)) }
    }

    fun validarFormulario(): Boolean {
        val actual = _estado.value
        val nuevosErrores = RegistroErrores(
            nombre = errorDeNombre(actual.nombre),
            correo = errorDeCorreo(actual.correo),
            clave = errorDeClave(actual.clave),
            repetirClave = errorDeRepetirClave(actual.clave, actual.repetirClave)
        )
        _estado.update { it.copy(errores = nuevosErrores) }
        return nuevosErrores == RegistroErrores()
    }

    // Si sale bien, entrega el usuario nuevo para dejar la sesión abierta.
    fun registrar(onExito: (UsuarioEntity) -> Unit) {
        if (!validarFormulario()) return

        viewModelScope.launch {
            val actual = _estado.value
            _estado.update { it.copy(cargando = true) }
            try {
                val usuario = repositorio.registrar(actual.nombre, actual.correo, actual.clave)
                _estado.value = RegistroUiState()
                onExito(usuario)
            } catch (e: Exception) {
                mostrarError(e)
            }
        }
    }

    // mensajeDeError ya distingue el tipo de error: el mensaje del servidor, sin conexión o uno inesperado.
    private fun mostrarError(e: Throwable) {
        _estado.update {
            it.copy(cargando = false, errores = it.errores.copy(general = mensajeDeError(e)))
        }
    }
}
