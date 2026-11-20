package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.appjuntavecinos.data.model.HistorialPago
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.utils.notificaciones.Aviso
import com.example.appjuntavecinos.utils.notificaciones.avisosDeMovimientos
import com.example.appjuntavecinos.utils.notificaciones.avisosNuevos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Recuerda cómo estaban las reservas, los pagos y el historial de la Tesorería en la revisión anterior,
// para avisar solo lo que cambió. También lleva la lista de la campana y cuántos movimientos no se han visto.
class AvisosViewModel(
    application: Application,
    private val repositorio: JuntaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application))

    private var reservasAntes: List<ReservaEntity>? = null
    private var pagadasAntes: Set<Int>? = null
    private var salas: Map<Int, String> = emptyMap()
    private var ultimoMovimientoAntes: Int? = null

    // Lo que muestra la campana: todos los cambios en los pagos, lo más nuevo primero
    private val _movimientos = MutableStateFlow<List<HistorialPago>>(emptyList())
    val movimientos: StateFlow<List<HistorialPago>> = _movimientos.asStateFlow()

    // El número rojo de la campana: movimientos de otros que llegaron desde que se abrió la campana por última vez
    private val _noVistos = MutableStateFlow(0)
    val noVistos: StateFlow<Int> = _noVistos.asStateFlow()

    // Al iniciar o cambiar de sesión se olvida la foto anterior: lo de otra persona no se avisa
    fun reiniciar() {
        reservasAntes = null
        pagadasAntes = null
        ultimoMovimientoAntes = null
        _movimientos.value = emptyList()
        _noVistos.value = 0
    }

    // Se abrió la campana: el número vuelve a 0
    fun marcarVistos() {
        _noVistos.value = 0
    }

    // Pide al servidor las reservas y el historial de pagos, y devuelve los avisos de lo que cambió desde la
    // revisión anterior. Cada parte es independiente: si una falla, la otra sigue. Sin conexión no compara nada.
    suspend fun revisar(rol: String, miId: Int): List<Aviso> {
        return avisosDeReservas(rol) + avisosDeLaTesoreria(miId)
    }

    private suspend fun avisosDeReservas(rol: String): List<Aviso> {
        if (!repositorio.refrescarReservas()) return emptyList()
        if (salas.isEmpty()) {
            salas = repositorio.obtenerDependencias().associate { it.id to it.nombre }
        }
        val reservas = repositorio.reservasGuardadas()
        val pagadas = if (rol == "DIRECTIVA") emptySet() else repositorio.obtenerReservasPagadas().toSet()
        val avisos = avisosNuevos(rol, reservasAntes, reservas, pagadasAntes, pagadas, salas)
        reservasAntes = reservas
        pagadasAntes = pagadas
        return avisos
    }

    private suspend fun avisosDeLaTesoreria(miId: Int): List<Aviso> {
        val historial = try {
            repositorio.obtenerHistorialPagos()
        } catch (e: Exception) {
            return emptyList()
        }
        val avisos = avisosDeMovimientos(ultimoMovimientoAntes, historial, miId)
        _movimientos.value = historial
        _noVistos.value += avisos.size
        ultimoMovimientoAntes = historial.maxOfOrNull { it.id } ?: 0
        return avisos
    }
}
