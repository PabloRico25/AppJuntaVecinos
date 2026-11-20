package com.example.appjuntavecinos.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Un Retrofit aparte para la API externa, como RetrofitInstance en el ejemplo del docente. No lleva el
// TokenInterceptor: el token de la junta no se envía a un servicio de terceros, y no pasa por el gateway.
object FeriadosInstance {

    private const val URL_BASE = "https://date.nager.at/"

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val api: FeriadosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FeriadosApiService::class.java)
    }
}
