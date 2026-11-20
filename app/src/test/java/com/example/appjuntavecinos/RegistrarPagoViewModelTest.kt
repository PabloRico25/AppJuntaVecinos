package com.example.appjuntavecinos

import android.app.Application
import android.net.Uri
import com.example.appjuntavecinos.data.model.DependenciaComunitariaEntity
import com.example.appjuntavecinos.data.model.RegistrarPagoErrores
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.RegistrarPagoViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrarPagoViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    // 2026-11-01 en milisegundos (UTC): una fecha pasada, válida para un pago
    val primeroDeNoviembre = 1793491200000L
    val reserva = ReservaEntity(
        id = 4, dependenciaId = 1, vecinoId = 7, fecha = "2026-11-10",
        horaInicio = "14:00", horaFin = "16:00", estado = "CONFIRMADA", fechaSolicitud = "2026-11-01"
    )

    fun repositorio(): JuntaRepository {
        val repo = mockk<JuntaRepository>(relaxed = true)
        coEvery { repo.obtenerDependencias() } returns listOf(DependenciaComunitariaEntity(id = 1, nombre = "Salón Principal"))
        coEvery { repo.obtenerReservasPorPagar() } returns listOf(reserva)
        return repo
    }

    fun crear(repo: JuntaRepository = repositorio()) = RegistrarPagoViewModel(mockk<Application>(relaxed = true), repo)

    // Llena un arriendo válido, sin comprobante
    fun RegistrarPagoViewModel.llenarArriendo() {
        onTipoChange("ARRIENDO")
        onReservaChange(reserva)
        onMontoChange("25000")
        onFechaChange(primeroDeNoviembre)
        onConfirmaChange(true)
    }

    "al abrir carga las reservas por cobrar y arma su etiqueta" {
        val vm = crear()

        vm.reservas.value shouldBe listOf(reserva)
        vm.etiquetaReserva(reserva) shouldBe "Salón Principal, 10-11-2026, 14:00 a 16:00"
    }

    "el formulario vacío marca todos los campos obligatorios" {
        val vm = crear()

        vm.validarFormulario() shouldBe false

        val errores = vm.estado.value.errores
        errores.tipo shouldBe "Elige el tipo de pago"
        errores.monto shouldBe "Escribe el monto"
        errores.fecha shouldBe "Elige la fecha del pago"
        errores.confirma shouldBe "Debes confirmar el registro"
    }

    "un arriendo sin reserva y un consumo sin categoría no pasan" {
        val vm = crear()
        vm.onTipoChange("ARRIENDO")
        vm.validarFormulario()
        vm.estado.value.errores.reserva shouldBe "Elige la reserva que se paga"

        vm.onTipoChange("CONSUMO_BASICO")
        vm.validarFormulario()
        vm.estado.value.errores.categoria shouldBe "Elige la categoría del gasto"
    }

    "cambiar el tipo borra la reserva y la categoría elegidas" {
        val vm = crear()
        vm.onTipoChange("CONSUMO_BASICO")
        vm.onCategoriaChange("AGUA")

        vm.onTipoChange("ARRIENDO")

        vm.estado.value.categoria shouldBe ""
        vm.estado.value.reserva.shouldBeNull()
    }

    "el monto solo acepta dígitos, hasta 9, y debe ser mayor que 0" {
        val vm = crear()
        vm.onMontoChange("12a")
        vm.onMontoChange("1234567890")
        vm.estado.value.monto shouldBe ""

        vm.onMontoChange("0")
        vm.validarFormulario()
        vm.estado.value.errores.monto shouldBe "El monto debe ser mayor que 0"
    }

    "una fecha futura no se acepta" {
        val vm = crear()
        vm.onFechaChange(4102444800000L) // 2100-01-01

        vm.validarFormulario()

        vm.estado.value.errores.fecha shouldBe "La fecha del pago no puede ser futura"
    }

    "si se pide comprobante hay que elegir una imagen" {
        val vm = crear()
        vm.llenarArriendo()
        vm.onAdjuntarChange(true)

        vm.validarFormulario() shouldBe false
        vm.estado.value.errores.comprobante shouldBe "Elige una imagen o desactiva el comprobante"

        val uri = mockk<Uri>()
        every { uri.toString() } returns "content://galeria/1"
        vm.onComprobanteElegido(uri)
        vm.estado.value.comprobante shouldBe "content://galeria/1"

        vm.onAdjuntarChange(false)
        vm.estado.value.comprobante.shouldBeNull()
    }

    "un arriendo completo pasa la validación sin errores" {
        val vm = crear()
        vm.llenarArriendo()
        vm.onDescripcionChange("Pago en efectivo")

        vm.validarFormulario() shouldBe true
        vm.estado.value.errores shouldBe RegistrarPagoErrores()
    }

    "solo la Tesorería puede registrar pagos" {
        val repo = repositorio()
        val vm = crear(repo)
        vm.llenarArriendo()

        vm.guardar(puedeRegistrar = false) {}

        vm.estado.value.errores.general shouldBe "Solo la Tesorería puede registrar pagos"
        coVerify(exactly = 0) { repo.crearPago(any(), any(), any(), any(), any(), any(), any()) }
    }

    "guardar un arriendo envía la reserva, el monto y la fecha al servidor" {
        val repo = repositorio()
        val vm = crear(repo)
        vm.llenarArriendo()
        vm.onDescripcionChange("  Pago en efectivo  ")
        var exito = false

        vm.guardar(puedeRegistrar = true) { exito = true }

        exito shouldBe true
        coVerify { repo.crearPago(4, "ARRIENDO", "", 25000, "2026-11-01", null, "Pago en efectivo") }
    }

    "un consumo básico se envía con su categoría y sin reserva" {
        val repo = repositorio()
        val vm = crear(repo)
        vm.onTipoChange("CONSUMO_BASICO")
        vm.onCategoriaChange("AGUA")
        vm.onMontoChange("18000")
        vm.onFechaChange(primeroDeNoviembre)
        vm.onConfirmaChange(true)

        vm.guardar(puedeRegistrar = true) {}

        coVerify { repo.crearPago(null, "CONSUMO_BASICO", "AGUA", 18000, "2026-11-01", null, "") }
    }

    "si el servidor falla se muestra el error y se puede volver a intentar" {
        val repo = repositorio()
        coEvery { repo.crearPago(any(), any(), any(), any(), any(), any(), any()) } throws IOException("sin red")
        val vm = crear(repo)
        vm.llenarArriendo()

        vm.guardar(puedeRegistrar = true) {}

        vm.estado.value.errores.general shouldBe "No se pudo conectar con el servidor. Revisa que esté encendido"
        vm.estado.value.guardando shouldBe false
    }

    "un aviso del selector de imágenes queda en el campo del comprobante" {
        val vm = crear()

        vm.avisarComprobante("No se pudo abrir la cámara")

        vm.estado.value.errores.comprobante shouldBe "No se pudo abrir la cámara"
    }
})
