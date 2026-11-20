package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appjuntavecinos.data.model.DependenciaComunitariaEntity
import com.example.appjuntavecinos.data.model.PagoEntity
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.remote.mensajeDeError
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.ui.components.estructura.ActualizarAlVolver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class PagosViewModel(
    application: Application,
    private val repositorio: JuntaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application))

    val pagos: Flow<List<PagoEntity>> = repositorio.observarPagos()

    private val _dependencias = MutableStateFlow<List<DependenciaComunitariaEntity>>(emptyList())
    val dependencias: StateFlow<List<DependenciaComunitariaEntity>> = _dependencias.asStateFlow()

    private val _usuarios = MutableStateFlow<List<UsuarioEntity>>(emptyList())
    val usuarios: StateFlow<List<UsuarioEntity>> = _usuarios.asStateFlow()

    // No visto en clase: combine junta reservas y pagos para saber cuáles faltan por cobrar
    val reservasPorCobrar: Flow<List<ReservaEntity>> = combine(
        repositorio.observarTodasLasReservas(),
        repositorio.observarPagos()
    ) { reservas, pagos ->
        val yaPagadas = pagos.filter { it.tipo == "ARRIENDO" }.mapNotNull { it.reservaId }.toSet()
        reservas.filter { it.estado == "CONFIRMADA" && it.id !in yaPagadas }
    }

    init {
        viewModelScope.launch {
            _dependencias.value = repositorio.obtenerDependencias()
            _usuarios.value = repositorio.obtenerUsuarios()
        }
    }

    // Pide las reservas y los pagos al servidor. La pantalla lo llama cada vez que se muestra (ver ActualizarAlVolver)
    fun actualizar() {
        viewModelScope.launch {
            repositorio.refrescarReservas()
            repositorio.refrescarPagos()
        }
    }

    // El error del campo monto al editar, o null si está bien. Las mismas reglas que al registrar.
    fun errorMonto(texto: String): String? {
        val monto = texto.toIntOrNull()
        return when {
            texto.isBlank() -> "Escribe el monto"
            monto == null || texto.length > 9 -> "Escribe solo números"
            monto <= 0 -> "El monto debe ser mayor que 0"
            else -> null
        }
    }

    // Editar o eliminar exige explicar por qué: lo verá toda la comunidad en la campana. El servidor también lo revisa.
    fun errorMotivo(texto: String): String? {
        val motivo = texto.trim()
        return when {
            motivo.length < 10 -> "Escribe el motivo del cambio (al menos 10 letras)"
            motivo.length > 200 -> "El motivo es muy largo"
            else -> null
        }
    }

    // Corrige el monto y la descripción. El servidor vuelve a revisar que sea Tesorería.
    fun editar(
        pago: PagoEntity,
        montoTexto: String,
        descripcion: String,
        motivo: String,
        puedeEditar: Boolean,
        onResultado: (String) -> Unit
    ) {
        if (!puedeEditar) {
            onResultado("Solo la Tesorería puede editar pagos")
            return
        }
        val error = errorMonto(montoTexto) ?: errorMotivo(motivo)
        if (error != null) {
            onResultado(error)
            return
        }
        viewModelScope.launch {
            try {
                repositorio.actualizarPago(pago, montoTexto.toInt(), descripcion.trim(), motivo.trim())
                onResultado("Pago actualizado")
            } catch (e: Exception) {
                onResultado(mensajeDeError(e))
            }
        }
    }

    fun eliminar(pago: PagoEntity, motivo: String, puedeEliminar: Boolean, onResultado: (String) -> Unit) {
        if (!puedeEliminar) {
            onResultado("Solo la Tesorería puede eliminar pagos")
            return
        }
        val error = errorMotivo(motivo)
        if (error != null) {
            onResultado(error)
            return
        }
        viewModelScope.launch {
            try {
                repositorio.eliminarPago(pago, motivo.trim())
                onResultado("Pago eliminado")
            } catch (e: Exception) {
                onResultado(mensajeDeError(e))
            }
        }
    }
}