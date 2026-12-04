package com.example.appjuntavecinos

import android.app.Application
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.data.repository.JuntaRepository
import com.example.appjuntavecinos.viewmodel.LoginViewModel
import com.example.appjuntavecinos.viewmodel.PerfilViewModel
import com.example.appjuntavecinos.viewmodel.RecuperarViewModel
import com.example.appjuntavecinos.viewmodel.RegistroViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

// Al fallar, mensajeDeError distingue tres casos: el servidor respondió con un error (HttpException), no hubo
// conexión (IOException) y cualquier otro fallo inesperado. Aquí se prueban los dos últimos en los ViewModel.
@OptIn(ExperimentalCoroutinesApi::class)
class ErroresDeConexionTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    val sinConexion = "No se pudo conectar con el servidor. Revisa que esté encendido"
    val inesperado = "Ocurrió un error inesperado"
    val app = mockk<Application>(relaxed = true)
    val juan = UsuarioEntity(id = 1, nombre = "Juan Pérez", correo = "juan.perez@zaror.test", clave = "", rol = "VECINO")

    "login sin conexión avisa que no se pudo conectar" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.iniciarSesion(any(), any()) } throws IOException()
        val vm = LoginViewModel(app, repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")
        vm.onClaveChange("1234")

        vm.iniciarSesion { }

        vm.estado.value.errores.general shouldBe sinConexion
        vm.estado.value.cargando shouldBe false
    }

    "login con un fallo inesperado muestra el mensaje genérico" {
        val repositorio = mockk<JuntaRepository>()
        coEvery { repositorio.iniciarSesion(any(), any()) } throws IllegalStateException()
        val vm = LoginViewModel(app, repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")
        vm.onClaveChange("1234")

        vm.iniciarSesion { }

        vm.estado.value.errores.general shouldBe inesperado
    }

    "registro sin conexión y con fallo inesperado" {
        val repositorio = mockk<JuntaRepository>()
        val vm = RegistroViewModel(app, repositorio)
        vm.onNombreChange("Rosa Díaz")
        vm.onCorreoChange("rosa@zaror.test")
        vm.onClaveChange("1234")
        vm.onRepetirClaveChange("1234")

        coEvery { repositorio.registrar(any(), any(), any()) } throws IOException()
        vm.registrar { }
        vm.estado.value.errores.general shouldBe sinConexion

        coEvery { repositorio.registrar(any(), any(), any()) } throws IllegalStateException()
        vm.registrar { }
        vm.estado.value.errores.general shouldBe inesperado
    }

    "perfil sin conexión y con fallo inesperado" {
        val repositorio = mockk<JuntaRepository>()
        val vm = PerfilViewModel(app, repositorio)
        vm.cargar(juan)

        coEvery { repositorio.actualizarPerfil(any(), any()) } throws IOException()
        vm.guardar { }
        vm.estado.value.errores.general shouldBe sinConexion

        coEvery { repositorio.actualizarPerfil(any(), any()) } throws IllegalStateException()
        vm.guardar { }
        vm.estado.value.errores.general shouldBe inesperado
        vm.estado.value.guardado shouldBe false
    }

    "recuperar clave: sin conexión al pedir el código y fallo inesperado al cambiar la clave" {
        val repositorio = mockk<JuntaRepository>()
        val vm = RecuperarViewModel(app, repositorio)
        vm.onCorreoChange("juan.perez@zaror.test")

        coEvery { repositorio.recuperarClave(any()) } throws IOException()
        vm.pedirCodigo()
        vm.estado.value.errores.general shouldBe sinConexion
        vm.estado.value.codigoPedido shouldBe false

        vm.onCodigoChange("123456")
        vm.onClaveNuevaChange("nueva1")
        vm.onRepetirClaveChange("nueva1")
        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws IOException()
        vm.cambiarClave()
        vm.estado.value.errores.general shouldBe sinConexion

        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws IllegalStateException()
        vm.cambiarClave()
        vm.estado.value.errores.general shouldBe inesperado
        vm.estado.value.listo shouldBe false
    }
})
