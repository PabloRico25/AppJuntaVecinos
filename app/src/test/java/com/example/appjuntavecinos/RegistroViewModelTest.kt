package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.RegistroViewModel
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
class RegistroViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    val rosa = UsuarioEntity(id = 9, nombre = "Rosa Díaz", correo = "rosa@zaror.test", clave = "", rol = "VECINO")

    fun crear(repositorio: JuntaRepository) = RegistroViewModel(mockk<Application>(relaxed = true), repositorio)

    fun RegistroViewModel.escribir(nombre: String, correo: String, clave: String, repetir: String) {
        onNombreChange(nombre)
        onCorreoChange(correo)
        onClaveChange(clave)
        onRepetirClaveChange(repetir)
    }

    "con el formulario vacío se avisa en cada campo y no se llama al servidor" {
        val repositorio = mockk<JuntaRepository>()
        val vm = crear(repositorio)

        vm.registrar { }

        val errores = vm.estado.value.errores
        errores.nombre shouldBe "Escribe tu nombre"
        errores.correo shouldBe "Escribe tu correo"
        errores.clave shouldBe "Escribe tu clave"
        errores.repetirClave shouldBe "Repite tu clave"
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any()) }
    }

    "si las claves no coinciden se avisa en el campo de repetir" {
        val vm = crear(mockk())
        vm.escribir("Rosa Díaz", "rosa@zaror.test", "1234", "4321")

        vm.validarFormulario() shouldBe false
        vm.estado.value.errores.repetirClave shouldBe "Las claves no coinciden"
        vm.estado.value.errores.clave.shouldBeNull()
    }

    "escribir en un campo borra el error que tenía" {
        val vm = crear(mockk())
        vm.validarFormulario()

        vm.onNombreChange("R")

        vm.estado.value.errores.nombre.shouldBeNull()
    }

    "un registro correcto entrega el usuario nuevo" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.registrar("Rosa Díaz", "rosa@zaror.test", "1234") } returns rosa
        val vm = crear(repositorio)
        vm.escribir("Rosa Díaz", "rosa@zaror.test", "1234", "1234")
        var recibido: UsuarioEntity? = null

        vm.registrar { recibido = it }

        recibido shouldBe rosa
        vm.estado.value.cargando shouldBe false
    }

    "si el correo ya tiene cuenta se muestra el mensaje del servidor" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.registrar(any(), any(), any()) } throws errorHttp(409, "Ese correo ya tiene una cuenta")
        val vm = crear(repositorio)
        vm.escribir("Rosa Díaz", "rosa@zaror.test", "1234", "1234")
        var entro = false

        vm.registrar { entro = true }

        entro shouldBe false
        vm.estado.value.errores.general shouldBe "Ese correo ya tiene una cuenta"
        vm.estado.value.cargando shouldBe false
    }
})
