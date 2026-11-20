package com.example.appjuntavecinos.utils.notificaciones

import com.example.appjuntavecinos.data.model.HistorialPago
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.utils.formato.fechaParaMostrar
import com.example.appjuntavecinos.utils.formato.nombreDelCargo
import java.text.NumberFormat
import java.util.Locale

// Cada 10 segundos la app vuelve a pedir las reservas y el historial de pagos mientras hay una sesión abierta
const val INTERVALO_AVISOS_MS = 10_000L

// Una notificación por mostrar. El id distingue el tipo de aviso para que uno no reemplace a otro.
data class Aviso(val id: Int, val titulo: String, val texto: String)

// Compara lo que había en la revisión anterior con lo que entrega el servidor ahora y decide qué avisar.
// La primera revisión (anteriores en null) no avisa nada: solo deja la foto de partida.
// Cada perfil recibe avisos de lo que hace el otro, nunca de lo que hizo él mismo:
// la directiva sabe de solicitudes nuevas y cancelaciones; el vecino, de confirmaciones, rechazos y pagos.
fun avisosNuevos(
    rol: String,
    anteriores: List<ReservaEntity>?,
    actuales: List<ReservaEntity>,
    pagadasAntes: Set<Int>?,
    pagadasAhora: Set<Int>,
    salas: Map<Int, String>
): List<Aviso> {
    if (anteriores == null) return emptyList()
    val estadoAntes = anteriores.associate { it.id to it.estado }
    val avisos = mutableListOf<Aviso>()

    for (reserva in actuales) {
        val antes = estadoAntes[reserva.id]
        val detalle = detalleDe(reserva, salas)
        if (rol == "DIRECTIVA") {
            if (antes == null && reserva.estado == "PENDIENTE") {
                avisos.add(Aviso(reserva.id * 10 + 1, "Nueva solicitud de reserva", detalle))
            }
            if (antes != null && antes != "CANCELADA" && reserva.estado == "CANCELADA") {
                avisos.add(Aviso(reserva.id * 10 + 2, "Un vecino canceló su reserva", detalle))
            }
        } else {
            if (antes == "PENDIENTE" && reserva.estado == "CONFIRMADA") {
                avisos.add(Aviso(reserva.id * 10 + 3, "Tu reserva fue confirmada", detalle))
            }
            if (antes == "PENDIENTE" && reserva.estado == "RECHAZADA") {
                avisos.add(Aviso(reserva.id * 10 + 4, "Tu reserva fue rechazada", detalle))
            }
            if (pagadasAntes != null && reserva.id in pagadasAhora && reserva.id !in pagadasAntes) {
                avisos.add(Aviso(reserva.id * 10 + 5, "Pago registrado", "$detalle. Tu ticket QR ya está disponible"))
            }
        }
    }
    return avisos
}

// ---------- movimientos de la Tesorería ----------

// "Tesorería editó un pago", "Tesorería registró un pago"... Usa el cargo, no el nombre de la persona.
fun tituloMovimiento(cambio: HistorialPago): String {
    val quien = nombreDelCargo(cambio.cargo)
    return when (cambio.accion) {
        "REGISTRADO" -> "$quien registró un pago"
        "EDITADO" -> "$quien editó un pago"
        "ELIMINADO" -> "$quien eliminó un pago"
        else -> "$quien cambió un pago"
    }
}

// "Agua: $11.111 → $22.222. Motivo: boleta corregida"
fun detalleMovimiento(cambio: HistorialPago): String {
    val concepto = if (cambio.tipo == "ARRIENDO") "Arriendo"
    else cambio.categoria.lowercase().replaceFirstChar { it.uppercase() }
    val montos = when (cambio.accion) {
        "EDITADO" -> "${pesos(cambio.montoAnterior)} → ${pesos(cambio.montoNuevo)}"
        "ELIMINADO" -> pesos(cambio.montoAnterior)
        else -> pesos(cambio.montoNuevo)
    }
    val base = "$concepto: $montos (${fechaParaMostrar(cambio.fechaPago)})"
    return if (cambio.motivo.isBlank()) base else "$base. Motivo: ${cambio.motivo}"
}

// Los cambios con id mayor que el último revisado pasan a ser avisos, menos los que hizo la propia persona.
// Sin revisión anterior (ultimoIdAnterior en null) no avisa nada: es la foto de partida.
fun avisosDeMovimientos(ultimoIdAnterior: Int?, historial: List<HistorialPago>, miId: Int): List<Aviso> {
    if (ultimoIdAnterior == null) return emptyList()
    return historial
        .filter { it.id > ultimoIdAnterior && it.usuarioId != miId }
        .sortedBy { it.id }
        .map { Aviso(1_000_000 + it.id, tituloMovimiento(it), detalleMovimiento(it)) }
}

private fun pesos(monto: Int?): String {
    if (monto == null) return "-"
    return "$" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(monto)
}

private fun detalleDe(reserva: ReservaEntity, salas: Map<Int, String>): String {
    val sala = salas[reserva.dependenciaId] ?: "Sala"
    return "$sala, ${fechaParaMostrar(reserva.fecha)} de ${reserva.horaInicio} a ${reserva.horaFin}"
}
