package com.example.appjuntavecinos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appjuntavecinos.data.model.DependenciaComunitariaEntity
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.remote.mensajeDeError
import com.example.appjuntavecinos.data.repository.FeriadoRepository
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.utils.formato.fechaDeHoy
import com.example.appjuntavecinos.utils.formato.fechaDesdeMillis
import com.example.appjuntavecinos.utils.reservas.BloqueHorario
import com.example.appjuntavecinos.utils.reservas.calcularBloques
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DisponibilidadViewModel(
    application: Application,
    private val repositorio: JuntaRepository,
    private val feriados: FeriadoRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, JuntaRepository(application), FeriadoRepository())

    private val _dependencias = MutableStateFlow<List<DependenciaComunitariaEntity>>(emptyList())
    val dependencias: StateFlow<List<DependenciaComunitariaEntity>> = _dependencias.asStateFlow()

    private val _usuarios = MutableStateFlow<List<UsuarioEntity>>(emptyList())
    val usuarios: StateFlow<List<UsuarioEntity>> = _usuarios.asStateFlow()

    private val _dependenciaId = MutableStateFlow(0)
    val dependenciaId: StateFlow<Int> = _dependenciaId.asStateFlow()

    private val _fecha = MutableStateFlow(fechaDeHoy())
    val fecha: StateFlow<String> = _fecha.asStateFlow()

    private val _bloques = MutableStateFlow<List<BloqueHorario>>(emptyList())
    val bloques: StateFlow<List<BloqueHorario>> = _bloques.asStateFlow()

    // Empieza en true: la pantalla muestra el esqueleto desde que se abre, mientras llegan las salas
    private val _cargando = MutableStateFlow(true)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    // El mensaje cuando fallan los bloques de la sala y el día elegidos
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Distinto del anterior: no hay salas que elegir (ni guardadas ni del servidor)
    private val _errorSalas = MutableStateFlow<String?>(null)
    val errorSalas: StateFlow<String?> = _errorSalas.asStateFlow()

    // El nombre del feriado del día elegido (API externa), o null si es un día normal
    private val _feriado = MutableStateFlow<String?>(null)
    val feriado: StateFlow<String?> = _feriado.asStateFlow()

    // Si la API de feriados no responde, se avisa aparte: los bloques del servidor siguen funcionando
    private val _errorFeriado = MutableStateFlow<String?>(null)
    val errorFeriado: StateFlow<String?> = _errorFeriado.asStateFlow()

    // La carga de bloques que está en curso; si el usuario cambia de sala o de fecha, se cancela
    private var cargaEnCurso: Job? = null
    private var consultaFeriado: Job? = null

    init {
        cargarSalas()
        consultarFeriado()
    }

    private fun cargarSalas() {
        viewModelScope.launch {
            _cargando.value = true
            _errorSalas.value = null
            val lista = repositorio.obtenerDependencias()
            _dependencias.value = lista
            _usuarios.value = repositorio.obtenerUsuarios()
            if (lista.isNotEmpty()) {
                if (_dependenciaId.value == 0) {
                    _dependenciaId.value = lista.first().id
                }
                cargarBloques()
            } else {
                _errorSalas.value = "No se pudieron cargar las salas. Revisa tu conexión"
                _cargando.value = false
            }
        }
    }

    // Si no hay salas se vuelven a pedir; si las hay, se vuelven a pedir los bloques del día
    fun reintentar() {
        if (_dependencias.value.isEmpty()) {
            cargarSalas()
        } else {
            cargarBloques()
        }
    }

    fun onDependenciaChange(id: Int) {
        _dependenciaId.value = id
        cargarBloques()
    }

    fun onFechaChange(millis: Long?) {
        if (millis == null) return
        _fecha.value = fechaDesdeMillis(millis)
        cargarBloques()
        consultarFeriado()
    }

    // Consulta la API externa de feriados para la fecha elegida
    fun consultarFeriado() {
        val fecha = _fecha.value
        consultaFeriado?.cancel()
        consultaFeriado = viewModelScope.launch {
            _errorFeriado.value = null
            try {
                _feriado.value = feriados.feriadoDe(fecha)?.localName
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                _feriado.value = null
                _errorFeriado.value = "No se pudieron consultar los feriados"
            }
        }
    }

    // Pide al servidor los bloques ocupados de la sala y el día elegidos y arma los tramos libres
    private fun cargarBloques() {
        val dependenciaId = _dependenciaId.value
        val fecha = _fecha.value

        cargaEnCurso?.cancel()
        cargaEnCurso = viewModelScope.launch {
            _cargando.value = true
            _error.value = null
            try {
                val ocupados = repositorio.obtenerBloquesOcupados(dependenciaId, fecha)
                _bloques.value = calcularBloques(ocupados)
            } catch (e: Exception) {
                // Si la carga se canceló porque el usuario cambió de sala o de fecha, no es un error
                currentCoroutineContext().ensureActive()
                // Se vacían los bloques: mostrar los de otra sala o fecha como si fueran los actuales engañaría
                _bloques.value = emptyList()
                _error.value = mensajeDeError(e)
            }
            _cargando.value = false
        }
    }
}
