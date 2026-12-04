package com.example.appjuntavecinos.data.remote

import com.example.appjuntavecinos.data.model.BloqueDto
import com.example.appjuntavecinos.data.model.DependenciaComunitariaEntity
import com.example.appjuntavecinos.data.model.HistorialPago
import com.example.appjuntavecinos.data.model.IngresoDto
import com.example.appjuntavecinos.data.model.LoginRequest
import com.example.appjuntavecinos.data.model.LoginResponse
import com.example.appjuntavecinos.data.model.NuevaReservaRequest
import com.example.appjuntavecinos.data.model.NuevoPagoRequest
import com.example.appjuntavecinos.data.model.PagoEntity
import com.example.appjuntavecinos.data.model.PerfilRequest
import com.example.appjuntavecinos.data.model.RecuperarRequest
import com.example.appjuntavecinos.data.model.RecuperarResponse
import com.example.appjuntavecinos.data.model.RegistroRequest
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.model.RestablecerRequest
import com.example.appjuntavecinos.data.model.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Cada función es una ruta del gateway (CONTRATO_API.md, en el repositorio del backend). Son suspend, como en el ejemplo del docente.
// Los métodos POST, PUT y DELETE no se vieron en clase: la guía 14 pide investigarlos.
interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body pedido: LoginRequest): LoginResponse

    @POST("auth/registro")
    suspend fun registrar(@Body pedido: RegistroRequest): LoginResponse

    @POST("auth/recuperar")
    suspend fun recuperarClave(@Body pedido: RecuperarRequest): RecuperarResponse

    @POST("auth/restablecer")
    suspend fun restablecerClave(@Body pedido: RestablecerRequest)

    // El servidor sabe quién es por el token. Devuelve un token nuevo porque el nombre y el correo viajan dentro.
    @PUT("usuarios/yo")
    suspend fun actualizarPerfil(@Body pedido: PerfilRequest): LoginResponse

    @GET("usuarios")
    suspend fun obtenerUsuarios(): List<UsuarioDto>

    @GET("dependencias")
    suspend fun obtenerDependencias(): List<DependenciaComunitariaEntity>

    // El vecino recibe solo las suyas; la directiva, todas. "estado" es opcional.
    @GET("reservas")
    suspend fun obtenerReservas(@Query("estado") estado: String? = null): List<ReservaEntity>

    @POST("reservas")
    suspend fun crearReserva(@Body pedido: NuevaReservaRequest): ReservaEntity

    @PUT("reservas/{id}/cancelar")
    suspend fun cancelarReserva(@Path("id") id: Int): ReservaEntity

    @PUT("reservas/{id}/confirmar")
    suspend fun confirmarReserva(@Path("id") id: Int): ReservaEntity

    @PUT("reservas/{id}/rechazar")
    suspend fun rechazarReserva(@Path("id") id: Int): ReservaEntity

    @GET("reservas/ocupacion")
    suspend fun obtenerOcupacion(
        @Query("dependenciaId") dependenciaId: Int,
        @Query("fecha") fecha: String
    ): List<BloqueDto>

    @GET("accesos/usadas")
    suspend fun obtenerReservasUsadas(): List<Int>

    @POST("accesos")
    suspend fun registrarIngreso(@Body ingreso: IngresoDto): IngresoDto
    @GET("pagos")
    suspend fun obtenerPagos(): List<PagoEntity>

    @GET("pagos/pagadas")
    suspend fun obtenerReservasPagadas(): List<Int>

    @POST("pagos")
    suspend fun registrarPago(@Body pedido: NuevoPagoRequest): PagoEntity

    @PUT("pagos/{id}")
    suspend fun actualizarPago(@Path("id") id: Int, @Body pedido: NuevoPagoRequest): PagoEntity

    // El servidor responde 204, sin cuerpo: por eso se recibe la respuesta completa y no un objeto.
    // El motivo va en la dirección (?motivo=...), porque un DELETE no lleva cuerpo.
    @DELETE("pagos/{id}")
    suspend fun eliminarPago(@Path("id") id: Int, @Query("motivo") motivo: String): Response<Unit>

    @GET("pagos/historial")
    suspend fun obtenerHistorialPagos(): List<HistorialPago>
}