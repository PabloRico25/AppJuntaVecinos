package com.example.appjuntavecinos.utils.finanzas

import com.example.appjuntavecinos.data.model.PagoEntity

// Herencia y polimorfismo (mismo molde de Cuenta en el Banco Mi Patito: open class + open fun + override).
// Cada tipo de pago sabe cuánto entra y cuánto sale; quien calcula el resumen ya no pregunta por el tipo.
open class RegistroPago(val monto: Int, val fecha: String) {
    // Lo que este pago agrega a la caja de la junta
    open fun ingreso(): Int = 0

    // Lo que este pago saca de la caja de la junta
    open fun gasto(): Int = 0

    fun efectoEnSaldo(): Int = ingreso() - gasto()

    open fun descripcion(): String = "Pago"
}

// El arriendo de una sala es un ingreso
class PagoArriendo(monto: Int, fecha: String) : RegistroPago(monto, fecha) {
    override fun ingreso(): Int = monto

    override fun descripcion(): String = "Arriendo"
}

// El consumo básico (luz, agua, gas) es un gasto y además tiene categoría
class PagoConsumo(monto: Int, fecha: String, val categoria: String) : RegistroPago(monto, fecha) {
    override fun gasto(): Int = monto

    override fun descripcion(): String = "Consumo básico: $categoria"
}

// Convierte el pago guardado en el RegistroPago que corresponde a su tipo. Un tipo desconocido se ignora (null),
// igual que antes, cuando el resumen solo sumaba los dos tipos conocidos.
fun PagoEntity.aRegistroPago(): RegistroPago? = when (tipo) {
    "ARRIENDO" -> PagoArriendo(monto, fecha)
    "CONSUMO_BASICO" -> PagoConsumo(monto, fecha, categoria)
    else -> null
}
