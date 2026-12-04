package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.PerfilViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    val juan = UsuarioEntity(id = 1, nombre = "Juan Pérez", correo = "juan.perez@zaror.test", clave = "", rol = "VECINO")

    fun crear(repositorio: JuntaRepository) = PerfilViewModel(mockk<Application>(relaxed = true), repositorio)

    "al abrir la pantalla se cargan los datos de la sesión" {
        val vm = crear(mockk())

        vm.cargar(juan)

        vm.estado.value.nombre shouldBe "Juan Pérez"
        vm.estado.value.correo shouldBe "juan.perez@zaror.test"
    }

    "un nombre o un correo inválidos se rechazan sin llamar al servidor" {
        val repositorio = mockk<JuntaRepository>()
        val vm = crear(repositorio)
        vm.cargar(juan)
        vm.onNombreChange("")
        vm.onCorreoChange("juan")

        vm.guardar { }

        vm.estado.value.errores.nombre shouldBe "Escribe tu nombre"
        vm.estado.value.errores.correo shouldBe "Escribe un correo válido"
        coVerify(exactly = 0) { repositorio.actualizarPerfil(any(), any()) }
    }

    "guardar entrega el usuario actualizado y marca los cambios como guardados" {
        val repositorio = mockk<JuntaRepository>()
        val nuevo = juan.copy(nombre = "Juan Pérez Soto")
        coEvery { repositorio.actualizarPerfil("Juan Pérez Soto", "juan.perez@zaror.test") } returns nuevo
        val vm = crear(repositorio)
        vm.cargar(juan)
        vm.onNombreChange("Juan Pérez Soto")
        var recibido: UsuarioEntity? = null

        vm.guardar { recibido = it }

        recibido shouldBe nuevo
        vm.estado.value.guardado shouldBe true
        vm.estado.value.cargando shouldBe false
    }

    "si el correo es de otra persona se muestra el mensaje del servidor" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.actualizarPerfil(any(), any()) } throws errorHttp(409, "Ese correo ya lo usa otra cuenta")
        val vm = crear(repositorio)
        vm.cargar(juan)

        vm.guardar { }

        vm.estado.value.errores.general shouldBe "Ese correo ya lo usa otra cuenta"
        vm.estado.value.guardado shouldBe false
    }

    "escribir de nuevo quita el aviso de guardado y el error del campo" {
        val vm = crear(mockk())
        vm.cargar(juan)
        vm.onNombreChange("")
        vm.validarFormulario()

        vm.onNombreChange("Juan")

        vm.estado.value.errores.nombre.shouldBeNull()
        vm.estado.value.guardado shouldBe false
    }
})
