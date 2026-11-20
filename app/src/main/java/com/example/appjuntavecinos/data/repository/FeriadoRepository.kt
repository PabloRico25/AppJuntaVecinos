package com.example.appjuntavecinos.data.repository

import com.example.appjuntavecinos.data.model.Feriado
import com.example.appjuntavecinos.data.remote.FeriadosApiService
import com.example.appjuntavecinos.data.remote.FeriadosInstance

class FeriadoRepository(private val api: FeriadosApiService) {

    // El que usan los ViewModels; las pruebas pasan un FeriadosApiService falso
    constructor() : this(FeriadosInstance.api)

    // Los feriados de cada año se piden una sola vez mientras la app está abierta
    private val porAnio = mutableMapOf<Int, List<Feriado>>()

    // Devuelve el feriado nacional de la fecha (formato AAAA-MM-DD), o null si es un día normal.
    // Si no hay conexión, lanza el error para que la pantalla avise.
    suspend fun feriadoDe(fecha: String): Feriado? {
        val anio = fecha.substring(0, 4).toInt()
        val feriados = porAnio[anio] ?: api.obtenerFeriados(anio).also { porAnio[anio] = it }
        return feriados.firstOrNull { it.date == fecha && it.global }
    }
}
