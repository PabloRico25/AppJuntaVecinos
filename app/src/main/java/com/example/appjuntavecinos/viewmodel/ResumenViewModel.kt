package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.ui.components.estructura.ActualizarAlVolver
import com.example.appjuntavecinos.utils.finanzas.ResumenFinanciero
import com.example.appjuntavecinos.utils.finanzas.calcularResumen
import com.example.appjuntavecinos.utils.formato.fechaDeHoy
import com.example.appjuntavecinos.utils.formato.sumarMeses
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ResumenViewModel(
    application: Application,
    private val repositorio: JuntaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application))

    val mesActual: String = fechaDeHoy().take(7)

    // Pide los pagos al servidor. La pantalla lo llama cada vez que se muestra (ver ActualizarAlVolver)
    fun actualizar() {
        viewModelScope.launch {
            repositorio.refrescarPagos()
        }
    }

    private val _mes = MutableStateFlow(mesActual)
    val mes: StateFlow<String> = _mes.asStateFlow()

    // No visto en clase (lo integramos con permiso del docente): combine junta varios Flow en uno.
    val resumen: Flow<ResumenFinanciero> = combine(_mes, repositorio.observarPagos()) { mesElegido, pagos ->
        calcularResumen(pagos, mesElegido)
    }

    fun cambiarMes(cambio: Int) {
        _mes.update { sumarMeses(it, cambio) }
    }
}