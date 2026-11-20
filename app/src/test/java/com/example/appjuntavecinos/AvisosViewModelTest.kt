package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.DependenciaComunitariaEntity
import com.example.appjuntavecinos.data.model.HistorialPago
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.AvisosViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

class AvisosViewModelTest : StringSpec({

    fun reserva(id: Int, estado: String) = ReservaEntity(
        id = id, dependenciaId = 1, vecinoId = 7, fecha = "2026-12-08",
        horaInicio = "14:00", horaFin = "16:00", estado = estado, fechaSolicitud = "2026-11-19"
    )

    fun repositorio(): JuntaRepository {
        val repo = mockk<JuntaRepository>()
        coEvery { repo.refrescarReservas() } returns true
        coEvery { repo.obtenerDependencias() } returns listOf(DependenciaComunitariaEntity(id = 1, nombre = "Salón Principal"))
        coEvery { repo.obtenerReservasPagadas() } returns emptyList()
        coEvery { repo.obtenerHistorialPagos() } returns emptyList()
        return repo
    }

    fun crear(repo: JuntaRepository) = AvisosViewModel(mockk<Application>(relaxed = true), repo)

    "la directiva recibe aviso de la solicitud que llega entre dos revisiones" {
        val repo = repositorio()
        coEvery { repo.reservasGuardadas() } returnsMany listOf(emptyList(), listOf(reserva(1, "PENDIENTE")))
        val vm = crear(repo)

        vm.revisar("DIRECTIVA", 4).shouldBeEmpty()
        val avisos = vm.revisar("DIRECTIVA", 4)

        avisos.map { it.titulo } shouldBe listOf("Nueva solicitud de reserva")
        avisos.first().texto shouldBe "Salón Principal, 08-12-2026 de 14:00 a 16:00"
    }

    "el vecino recibe aviso de la confirmación y después del pago" {
        val repo = repositorio()
        coEvery { repo.reservasGuardadas() } returnsMany listOf(
            listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "CONFIRMADA")), listOf(reserva(1, "CONFIRMADA"))
        )
        coEvery { repo.obtenerReservasPagadas() } returnsMany listOf(emptyList(), emptyList(), listOf(1))
        val vm = crear(repo)

        vm.revisar("VECINO", 1).shouldBeEmpty()
        vm.revisar("VECINO", 1).map { it.titulo } shouldBe listOf("Tu reserva fue confirmada")
        vm.revisar("VECINO", 1).map { it.titulo } shouldBe listOf("Pago registrado")
    }

    "sin conexión no avisa nada ni cambia la foto anterior" {
        val repo = repositorio()
        coEvery { repo.refrescarReservas() } returnsMany listOf(true, false, true)
        coEvery { repo.reservasGuardadas() } returnsMany listOf(emptyList(), listOf(reserva(1, "PENDIENTE")))
        val vm = crear(repo)

        vm.revisar("DIRECTIVA", 4).shouldBeEmpty()
        vm.revisar("DIRECTIVA", 4).shouldBeEmpty()
        vm.revisar("DIRECTIVA", 4).map { it.titulo } shouldBe listOf("Nueva solicitud de reserva")
    }

    "reiniciar olvida la foto anterior: la siguiente revisión no avisa" {
        val repo = repositorio()
        coEvery { repo.reservasGuardadas() } returnsMany listOf(emptyList(), listOf(reserva(1, "PENDIENTE")))
        val vm = crear(repo)
        vm.revisar("DIRECTIVA", 4)

        vm.reiniciar()

        vm.revisar("DIRECTIVA", 4).shouldBeEmpty()
    }

    "la directiva no consulta los pagos y las salas se piden una sola vez" {
        val repo = repositorio()
        coEvery { repo.reservasGuardadas() } returns emptyList()
        val vm = crear(repo)

        vm.revisar("DIRECTIVA", 4)
        vm.revisar("DIRECTIVA", 4)

        coVerify(exactly = 0) { repo.obtenerReservasPagadas() }
        coVerify(exactly = 1) { repo.obtenerDependencias() }
    }

    fun cambio(id: Int, accion: String, usuarioId: Int? = 5) = HistorialPago(
        id = id, pagoId = 10, accion = accion, tipo = "CONSUMO_BASICO", categoria = "AGUA",
        montoAnterior = 11111, montoNuevo = 22222, fechaPago = "2026-11-19", motivo = "Boleta corregida",
        cargo = "TESORERIA", usuarioId = usuarioId, fechaHora = "2026-11-19T21:00:00"
    )

    "un movimiento nuevo de la Tesorería avisa al vecino y suma en la campana" {
        val repo = repositorio()
        coEvery { repo.reservasGuardadas() } returns emptyList()
        coEvery { repo.obtenerHistorialPagos() } returnsMany listOf(
            listOf(cambio(1, "REGISTRADO", null)),
            listOf(cambio(2, "EDITADO", null), cambio(1, "REGISTRADO", null))
        )
        val vm = crear(repo)

        vm.revisar("VECINO", 1).shouldBeEmpty()
        vm.noVistos.value shouldBe 0
        vm.movimientos.value.size shouldBe 1

        val avisos = vm.revisar("VECINO", 1)

        avisos.map { it.titulo } shouldBe listOf("Tesorería editó un pago")
        avisos.first().texto shouldBe "Agua: $11.111 → $22.222 (19-11-2026). Motivo: Boleta corregida"
        vm.noVistos.value shouldBe 1
        vm.movimientos.value.size shouldBe 2

        vm.marcarVistos()
        vm.noVistos.value shouldBe 0
    }

    "el tesorero no recibe aviso de lo que él mismo hizo" {
        val repo = repositorio()
        coEvery { repo.reservasGuardadas() } returns emptyList()
        coEvery { repo.obtenerHistorialPagos() } returnsMany listOf(emptyList(), listOf(cambio(1, "ELIMINADO", 5)))
        val vm = crear(repo)

        vm.revisar("DIRECTIVA", 5)
        vm.revisar("DIRECTIVA", 5).shouldBeEmpty()
        vm.noVistos.value shouldBe 0
    }

    "si el historial no responde, los avisos de reservas siguen llegando" {
        val repo = repositorio()
        coEvery { repo.obtenerHistorialPagos() } throws java.io.IOException("sin red")
        coEvery { repo.reservasGuardadas() } returnsMany listOf(emptyList(), listOf(reserva(1, "PENDIENTE")))
        val vm = crear(repo)

        vm.revisar("DIRECTIVA", 4)

        vm.revisar("DIRECTIVA", 4).map { it.titulo } shouldBe listOf("Nueva solicitud de reserva")
    }
})
