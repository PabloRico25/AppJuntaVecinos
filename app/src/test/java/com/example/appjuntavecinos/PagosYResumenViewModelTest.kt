package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.PagoEntity
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.PagosViewModel
import com.example.appjuntavecinos.viewmodel.ResumenViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PagosYResumenViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    fun reserva(id: Int, estado: String) = ReservaEntity(
        id = id, dependenciaId = 1, vecinoId = 7, fecha = "2026-11-10",
        horaInicio = "14:00", horaFin = "16:00", estado = estado, fechaSolicitud = "2026-11-01"
    )

    val pagos = listOf(
        PagoEntity(id = 1, reservaId = 1, tipo = "ARRIENDO", monto = 25000, fecha = "2026-11-05", registradoPorId = 5),
        PagoEntity(id = 2, tipo = "CONSUMO_BASICO", categoria = "AGUA", monto = 8000, fecha = "2026-11-06", registradoPorId = 5),
        PagoEntity(id = 3, tipo = "CONSUMO_BASICO", categoria = "GAS", monto = 5000, fecha = "2026-10-20", registradoPorId = 5)
    )

    fun repositorio(): JuntaRepository {
        val repo = mockk<JuntaRepository>(relaxed = true)
        every { repo.observarPagos() } returns flowOf(pagos)
        every { repo.observarTodasLasReservas() } returns flowOf(
            listOf(reserva(1, "CONFIRMADA"), reserva(2, "CONFIRMADA"), reserva(3, "PENDIENTE"))
        )
        return repo
    }

    "Pagos: por cobrar quedan las confirmadas que aún no tienen pago de arriendo" {
        val vm = PagosViewModel(mockk<Application>(relaxed = true), repositorio())

        vm.reservasPorCobrar.first().map { it.id } shouldBe listOf(2)
        vm.pagos.first().size shouldBe 3
    }

    "Pagos: actualizar pide reservas y pagos al servidor" {
        val repo = repositorio()
        PagosViewModel(mockk<Application>(relaxed = true), repo).actualizar()

        coVerify { repo.refrescarReservas() }
        coVerify { repo.refrescarPagos() }
        coVerify { repo.obtenerDependencias() }
        coVerify { repo.obtenerUsuarios() }
    }

    "Pagos: el monto al editar debe ser un número mayor que 0" {
        val vm = PagosViewModel(mockk<Application>(relaxed = true), repositorio())

        vm.errorMonto("") shouldBe "Escribe el monto"
        vm.errorMonto("12a") shouldBe "Escribe solo números"
        vm.errorMonto("0") shouldBe "El monto debe ser mayor que 0"
        vm.errorMonto("30000") shouldBe null
    }

    "Pagos: Tesorería corrige el monto y la descripción" {
        val repo = repositorio()
        var mensaje = ""

        PagosViewModel(mockk<Application>(relaxed = true), repo)
            .editar(pagos[0], "30000", "  Monto corregido  ", "  Boleta corregida por la empresa  ", puedeEditar = true) { mensaje = it }

        mensaje shouldBe "Pago actualizado"
        coVerify { repo.actualizarPago(pagos[0], 30000, "Monto corregido", "Boleta corregida por la empresa") }
    }

    "Pagos: Tesorería elimina un pago" {
        val repo = repositorio()
        var mensaje = ""

        PagosViewModel(mockk<Application>(relaxed = true), repo).eliminar(pagos[1], "Boleta corregida por la empresa", puedeEliminar = true) { mensaje = it }

        mensaje shouldBe "Pago eliminado"
        coVerify { repo.eliminarPago(pagos[1], "Boleta corregida por la empresa") }
    }

    "Pagos: otro cargo no puede editar ni eliminar, y un monto inválido no se envía" {
        val repo = repositorio()
        val vm = PagosViewModel(mockk<Application>(relaxed = true), repo)
        val mensajes = mutableListOf<String>()

        vm.editar(pagos[0], "30000", "", "Boleta corregida por la empresa", puedeEditar = false) { mensajes.add(it) }
        vm.eliminar(pagos[0], "Boleta corregida por la empresa", puedeEliminar = false) { mensajes.add(it) }
        vm.editar(pagos[0], "0", "", "Boleta corregida por la empresa", puedeEditar = true) { mensajes.add(it) }

        mensajes shouldBe listOf(
            "Solo la Tesorería puede editar pagos",
            "Solo la Tesorería puede eliminar pagos",
            "El monto debe ser mayor que 0"
        )
        coVerify(exactly = 0) { repo.actualizarPago(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repo.eliminarPago(any(), any()) }
    }

    "Pagos: si el servidor falla al editar o eliminar se muestra su mensaje" {
        val repo = repositorio()
        coEvery { repo.actualizarPago(any(), any(), any(), any()) } throws IOException("sin red")
        coEvery { repo.eliminarPago(any(), any()) } throws IOException("sin red")
        val vm = PagosViewModel(mockk<Application>(relaxed = true), repo)
        val mensajes = mutableListOf<String>()

        vm.editar(pagos[0], "30000", "", "Boleta corregida por la empresa", puedeEditar = true) { mensajes.add(it) }
        vm.eliminar(pagos[0], "Boleta corregida por la empresa", puedeEliminar = true) { mensajes.add(it) }

        mensajes shouldBe List(2) { "No se pudo conectar con el servidor. Revisa que esté encendido" }
    }

    "Resumen: suma ingresos y gastos solo del mes elegido" {
        val vm = ResumenViewModel(mockk<Application>(relaxed = true), repositorio())
        vm.cambiarMes(-(mesesDesde(vm.mesActual, "2026-11")))

        vm.mes.value shouldBe "2026-11"
        val resumen = vm.resumen.first()
        resumen.ingresos shouldBe 25000
        resumen.gastos shouldBe 8000
        resumen.saldo shouldBe 17000
    }

    "Resumen: cambiar de mes recalcula con los pagos de ese mes" {
        val vm = ResumenViewModel(mockk<Application>(relaxed = true), repositorio())
        vm.cambiarMes(-(mesesDesde(vm.mesActual, "2026-10")))

        vm.mes.value shouldBe "2026-10"
        vm.resumen.first().gastos shouldBe 5000
        vm.resumen.first().ingresos shouldBe 0
    }

    "Resumen: actualizar pide los pagos al servidor" {
        val repo = repositorio()
        ResumenViewModel(mockk<Application>(relaxed = true), repo).actualizar()

        coVerify { repo.refrescarPagos() }
    }

    "Pagos: editar o eliminar sin motivo no se envía" {
        val repo = repositorio()
        val vm = PagosViewModel(mockk<Application>(relaxed = true), repo)
        val mensajes = mutableListOf<String>()

        vm.errorMotivo("corto") shouldBe "Escribe el motivo del cambio (al menos 10 letras)"
        vm.errorMotivo("x".repeat(201)) shouldBe "El motivo es muy largo"
        vm.editar(pagos[0], "30000", "", "   ", puedeEditar = true) { mensajes.add(it) }
        vm.eliminar(pagos[0], "error", puedeEliminar = true) { mensajes.add(it) }

        mensajes shouldBe List(2) { "Escribe el motivo del cambio (al menos 10 letras)" }
        coVerify(exactly = 0) { repo.actualizarPago(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repo.eliminarPago(any(), any()) }
    }
})

// Cuántos meses hay desde "destino" hasta "actual" (ambos AAAA-MM), para ir a un mes fijo sin depender de hoy
private fun mesesDesde(actual: String, destino: String): Int {
    val (a1, m1) = actual.split("-").map { it.toInt() }
    val (a2, m2) = destino.split("-").map { it.toInt() }
    return (a1 - a2) * 12 + (m1 - m2)
}
