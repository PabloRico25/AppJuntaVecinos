package com.example.appjuntavecinos

import com.example.appjuntavecinos.data.model.PagoEntity
import com.example.appjuntavecinos.utils.finanzas.PagoArriendo
import com.example.appjuntavecinos.utils.finanzas.PagoConsumo
import com.example.appjuntavecinos.utils.finanzas.RegistroPago
import com.example.appjuntavecinos.utils.finanzas.aRegistroPago
import com.example.appjuntavecinos.utils.finanzas.calcularResumen
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class RegistroPagoTest : StringSpec({

    "un arriendo suma al saldo" {
        val pago: RegistroPago = PagoArriendo(40000, "2026-11-10")

        pago.ingreso() shouldBe 40000
        pago.gasto() shouldBe 0
        pago.efectoEnSaldo() shouldBe 40000
    }

    "un consumo básico resta del saldo y dice su categoría" {
        val pago: RegistroPago = PagoConsumo(24200, "2026-11-10", "AGUA")

        pago.efectoEnSaldo() shouldBe -24200
        pago.descripcion() shouldBe "Consumo básico: AGUA"
    }

    "una lista mezclada da el saldo correcto sin preguntar el tipo" {
        val pagos: List<RegistroPago> = listOf(
            PagoArriendo(40000, "2026-11-10"),
            PagoConsumo(24200, "2026-11-10", "AGUA"),
            PagoArriendo(60000, "2026-11-11")
        )

        pagos.sumOf { it.efectoEnSaldo() } shouldBe 75800
    }

    "cada pago guardado se convierte en la clase de su tipo" {
        val arriendo = PagoEntity(tipo = "ARRIENDO", monto = 1000, fecha = "2026-11-10", registradoPorId = 5)
        val consumo = PagoEntity(tipo = "CONSUMO_BASICO", categoria = "GAS", monto = 500, fecha = "2026-11-10", registradoPorId = 5)
        val raro = PagoEntity(tipo = "OTRO", monto = 1, fecha = "2026-11-10", registradoPorId = 5)

        (arriendo.aRegistroPago() is PagoArriendo) shouldBe true
        (consumo.aRegistroPago() is PagoConsumo) shouldBe true
        raro.aRegistroPago().shouldBeNull()
    }

    "el resumen del mes separa ingresos, gastos y categorías" {
        val pagos = listOf(
            PagoEntity(tipo = "ARRIENDO", monto = 40000, fecha = "2026-11-10", registradoPorId = 5),
            PagoEntity(tipo = "CONSUMO_BASICO", categoria = "AGUA", monto = 24200, fecha = "2026-11-10", registradoPorId = 5),
            PagoEntity(tipo = "CONSUMO_BASICO", categoria = "AGUA", monto = 800, fecha = "2026-11-12", registradoPorId = 5),
            PagoEntity(tipo = "ARRIENDO", monto = 99999, fecha = "2026-10-30", registradoPorId = 5)
        )

        val resumen = calcularResumen(pagos, "2026-11")

        resumen.ingresos shouldBe 40000
        resumen.gastos shouldBe 25000
        resumen.saldo shouldBe 15000
        resumen.gastosPorCategoria shouldBe mapOf("AGUA" to 25000)
    }
})
