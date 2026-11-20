package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.DependenciaComunitariaEntity
import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.ReservasDirectivaViewModel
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
class ReservasDirectivaViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    fun reserva(id: Int, estado: String) = ReservaEntity(
        id = id, dependenciaId = 1, vecinoId = 7, fecha = "2026-12-08",
        horaInicio = "14:00", horaFin = "16:00", estado = estado, fechaSolicitud = "2026-11-19"
    )

    fun repositorio(): JuntaRepository {
        val repo = mockk<JuntaRepository>(relaxed = true)
        every { repo.observarTodasLasReservas() } returns flowOf(
            listOf(reserva(1, "CONFIRMADA"), reserva(2, "PENDIENTE"), reserva(3, "RECHAZADA"))
        )
        coEvery { repo.obtenerDependencias() } returns listOf(DependenciaComunitariaEntity(id = 1, nombre = "Salón Principal"))
        coEvery { repo.obtenerUsuarios() } returns listOf(UsuarioEntity(id = 7, nombre = "Juan Pérez", correo = "", clave = "", rol = "VECINO"))
        return repo
    }

    fun crear(repo: JuntaRepository) = ReservasDirectivaViewModel(mockk<Application>(relaxed = true), repo)

    "las pendientes aparecen primero y se cargan salas y vecinos" {
        val vm = crear(repositorio())

        vm.reservas.first().map { it.id } shouldBe listOf(2, 1, 3)
        vm.dependencias.value.map { it.nombre } shouldBe listOf("Salón Principal")
        vm.usuarios.value.map { it.nombre } shouldBe listOf("Juan Pérez")
    }

    "actualizar vuelve a pedir las reservas al servidor" {
        val repo = repositorio()
        crear(repo).actualizar()

        coVerify { repo.refrescarReservas() }
    }

    "la Secretaría confirma una reserva pendiente" {
        val repo = repositorio()
        var mensaje = ""

        crear(repo).confirmar(reserva(2, "PENDIENTE"), puedeConfirmar = true) { mensaje = it }

        mensaje shouldBe "Reserva confirmada"
        coVerify { repo.confirmarReserva(reserva(2, "PENDIENTE")) }
    }

    "la Secretaría rechaza una reserva pendiente" {
        val repo = repositorio()
        var mensaje = ""

        crear(repo).rechazar(reserva(2, "PENDIENTE"), puedeConfirmar = true) { mensaje = it }

        mensaje shouldBe "Reserva rechazada"
        coVerify { repo.rechazarReserva(reserva(2, "PENDIENTE")) }
    }

    "otro cargo de la directiva no puede confirmar ni rechazar" {
        val repo = repositorio()
        val vm = crear(repo)
        val mensajes = mutableListOf<String>()

        vm.confirmar(reserva(2, "PENDIENTE"), puedeConfirmar = false) { mensajes.add(it) }
        vm.rechazar(reserva(2, "PENDIENTE"), puedeConfirmar = false) { mensajes.add(it) }

        mensajes shouldBe listOf("Solo la Secretaría puede confirmar reservas", "Solo la Secretaría puede rechazar reservas")
        coVerify(exactly = 0) { repo.confirmarReserva(any()) }
        coVerify(exactly = 0) { repo.rechazarReserva(any()) }
    }

    "una reserva que ya no está pendiente no se toca" {
        val repo = repositorio()
        val vm = crear(repo)

        vm.confirmar(reserva(1, "CONFIRMADA"), puedeConfirmar = true) {}
        vm.rechazar(reserva(3, "RECHAZADA"), puedeConfirmar = true) {}

        coVerify(exactly = 0) { repo.confirmarReserva(any()) }
        coVerify(exactly = 0) { repo.rechazarReserva(any()) }
    }

    "si el servidor falla se muestra su mensaje" {
        val repo = repositorio()
        coEvery { repo.confirmarReserva(any()) } throws IOException("sin red")
        coEvery { repo.rechazarReserva(any()) } throws IOException("sin red")
        val vm = crear(repo)
        val mensajes = mutableListOf<String>()

        vm.confirmar(reserva(2, "PENDIENTE"), puedeConfirmar = true) { mensajes.add(it) }
        vm.rechazar(reserva(2, "PENDIENTE"), puedeConfirmar = true) { mensajes.add(it) }

        mensajes shouldBe List(2) { "No se pudo conectar con el servidor. Revisa que esté encendido" }
    }
})
