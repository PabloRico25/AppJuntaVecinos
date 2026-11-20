package com.example.appjuntavecinos.data.remote

import com.example.appjuntavecinos.data.model.Feriado
import retrofit2.http.GET
import retrofit2.http.Path

// API externa: Nager.Date, un servicio público de feriados. No es parte del backend de la junta.
interface FeriadosApiService {

    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun obtenerFeriados(@Path("anio") anio: Int): List<Feriado>
}
