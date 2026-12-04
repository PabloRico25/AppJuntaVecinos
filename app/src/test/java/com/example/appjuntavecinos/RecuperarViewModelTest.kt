package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.RecuperarResponse
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.RecuperarViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    fun crear(repositorio: JuntaRepository) = RecuperarViewModel(mockk<Application>(relaxed = true), repositorio)

    "pedir el código sin correo, o con uno mal escrito, se rechaza sin llamar al servidor" {
        val repositorio = mockk<JuntaRepository>()
        val vm = crear(repositorio)

        vm.pedirCodigo()
        vm.estado.value.errores.correo shouldBe "Escribe tu correo"

        vm.onCorreoChange("juan")
        vm.pedirCodigo()
        vm.estado.value.errores.correo shouldBe "Escribe un correo válido"
        coVerify(exactly = 0) { repositorio.recuperarClave(any()) }
    }

    "al pedir el código se pasa al segundo paso y se guarda el código de demostración" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.recuperarClave("juan.perez@zaror.test") } returns RecuperarResponse("ok", "123456")
        val vm = crear(repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")

        vm.pedirCodigo()

        vm.estado.value.codigoPedido shouldBe true
        vm.estado.value.codigoDemo shouldBe "123456"
    }

    "sin modo demostración no hay código que mostrar" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.recuperarClave(any()) } returns RecuperarResponse("ok", null)
        val vm = crear(repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")

        vm.pedirCodigo()

        vm.estado.value.codigoPedido shouldBe true
        vm.estado.value.codigoDemo.shouldBeNull()
    }

    "el segundo paso valida el código y la clave nueva" {
        val repositorio = mockk<JuntaRepository>()
        val vm = crear(repositorio)
        vm.onClaveNuevaChange("12")
        vm.onRepetirClaveChange("13")

        vm.cambiarClave()

        val errores = vm.estado.value.errores
        errores.codigo shouldBe "Escribe el código"
        errores.claveNueva shouldBe "La clave debe tener al menos 4 caracteres"
        errores.repetirClave shouldBe "Las claves no coinciden"
        coVerify(exactly = 0) { repositorio.restablecerClave(any(), any(), any()) }
    }

    "con el código correcto se cambia la clave y queda listo" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.restablecerClave("juan.perez@zaror.test", "123456", "nueva1") } just Runs
        val vm = crear(repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")
        vm.onCodigoChange("123456")
        vm.onClaveNuevaChange("nueva1")
        vm.onRepetirClaveChange("nueva1")

        vm.cambiarClave()

        vm.estado.value.listo shouldBe true
    }

    "un código incorrecto muestra el mensaje del servidor y no queda listo" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws errorHttp(400, "El código no es válido o ya venció")
        val vm = crear(repositorio)
        vm.onCodigoChange("000000")
        vm.onClaveNuevaChange("nueva1")
        vm.onRepetirClaveChange("nueva1")

        vm.cambiarClave()

        vm.estado.value.listo shouldBe false
        vm.estado.value.errores.general shouldBe "El código no es válido o ya venció"
    }

    "reiniciar vuelve al primer paso con el formulario vacío" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.recuperarClave(any()) } returns RecuperarResponse("ok", "123456")
        val vm = crear(repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")
        vm.pedirCodigo()
        vm.onCodigoChange("123456")

        vm.reiniciar()

        vm.estado.value.codigoPedido shouldBe false
        vm.estado.value.correo shouldBe ""
        vm.estado.value.codigo shouldBe ""
        vm.estado.value.codigoDemo.shouldBeNull()
    }
})
