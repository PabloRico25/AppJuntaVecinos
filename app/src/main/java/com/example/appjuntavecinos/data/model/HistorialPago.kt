package com.example.appjuntavecinos.data.model

// Un cambio en los pagos, tal como lo registra el servidor: REGISTRADO, EDITADO o ELIMINADO.
// No se guarda en Room: se pide al servidor cada vez. A un vecino le llega sin usuarioId.
data class HistorialPago(
    val id: Int,
    val pagoId: Int,
    val accion: String,
    val tipo: String,
    val categoria: String = "",
    val montoAnterior: Int? = null,
    val montoNuevo: Int? = null,
    val fechaPago: String,
    val motivo: String = "",
    val cargo: String,
    val usuarioId: Int? = null,
    val fechaHora: String
)
