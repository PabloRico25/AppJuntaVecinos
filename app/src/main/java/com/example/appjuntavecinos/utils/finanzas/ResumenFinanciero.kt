package com.example.appjuntavecinos.utils.finanzas

import com.example.appjuntavecinos.data.model.PagoEntity

data class ResumenFinanciero(
    val ingresos: Int,
    val gastos: Int,
    val saldo: Int,
    val gastosPorCategoria: Map<String, Int>
)

fun calcularResumen(pagos: List<PagoEntity>, mes: String): ResumenFinanciero {
    // Polimorfismo: cada RegistroPago responde por sí mismo cuánto ingresa y cuánto gasta
    val delMes = pagos.filter { it.fecha.startsWith(mes) }.mapNotNull { it.aRegistroPago() }
    val ingresos = delMes.sumOf { it.ingreso() }
    val gastos = delMes.sumOf { it.gasto() }
    val porCategoria = delMes
        // No visto en clase: filterIsInstance se queda solo con los elementos de ese tipo (filter y groupBy sí se vieron).
        .filterIsInstance<PagoConsumo>()
        .groupBy { it.categoria }
        .mapValues { entrada -> entrada.value.sumOf { it.monto } }
    return ResumenFinanciero(ingresos, gastos, delMes.sumOf { it.efectoEnSaldo() },
        porCategoria)
}
