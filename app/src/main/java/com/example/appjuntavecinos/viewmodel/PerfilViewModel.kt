package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appjuntavecinos.data.model.PerfilErrores
import com.example.appjuntavecinos.data.model.PerfilUiState
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.remote.mensajeDeError
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.utils.validacion.errorDeCorreo
import com.example.appjuntavecinos.utils.validacion.errorDeNombre
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Edita el nombre y el correo de la persona con la sesión abierta. El rol y el cargo no se tocan.
class PerfilViewModel(
    application: Application,
    private val repositorio: JuntaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application))

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    // Rellena el formulario con los datos de la sesión. Se llama al abrir la pantalla.
    fun cargar(usuario: UsuarioEntity) {
        _estado.value = PerfilUiState(nombre = usuario.nombre, correo = usuario.correo)
    }

    fun onNombreChange(valor: String) {
        _estado.update { it.copy(nombre = valor, guardado = false, errores = it.errores.copy(nombre = null, general = null)) }
    }

    fun onCorreoChange(valor: String) {
        _estado.update { it.copy(correo = valor, guardado = false, errores = it.errores.copy(correo = null, general = null)) }
    }

    fun validarFormulario(): Boolean {
        val actual = _estado.value
        val nuevosErrores = PerfilErrores(
            nombre = errorDeNombre(actual.nombre),
            correo = errorDeCorreo(actual.correo)
        )
        _estado.update { it.copy(errores = nuevosErrores) }
        return nuevosErrores == PerfilErrores()
    }

    fun guardar(onExito: (UsuarioEntity) -> Unit) {
        if (!validarFormulario()) return

        viewModelScope.launch {
            val actual = _estado.value
            _estado.update { it.copy(cargando = true, guardado = false) }
            try {
                val usuario = repositorio.actualizarPerfil(actual.nombre, actual.correo)
                _estado.update {
                    it.copy(nombre = usuario.nombre, correo = usuario.correo, cargando = false, guardado = true)
                }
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
