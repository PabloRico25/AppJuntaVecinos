package com.example.appjuntavecinos

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appjuntavecinos.ui.screens.LoginScreen
import com.example.appjuntavecinos.ui.theme.AppJuntaVecinosTheme
import com.example.appjuntavecinos.viewmodel.LoginViewModel
import com.example.appjuntavecinos.viewmodel.PuertaViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pruebas de pantalla (Guía 15): se muestra la pantalla de Login de verdad, con su ViewModel, y se toca como lo haría
// una persona. Solo se prueban las validaciones y el gesto de la puerta: ninguna depende de la respuesta del servidor.
// Corren en un teléfono o emulador (src/androidTest). Compose UI Test usa una regla de JUnit 4, igual que la plantilla
// ExampleInstrumentedTest del docente.
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {

    @get:Rule
    val reglaCompose = createComposeRule()

    private var loginValido = false
    private var abrioRegistro = false
    private var abrioRecuperar = false

    private fun mostrarLogin() {
        val aplicacion = ApplicationProvider.getApplicationContext<Application>()
        val login = LoginViewModel(aplicacion)
        val puerta = PuertaViewModel(aplicacion)
        reglaCompose.setContent {
            AppJuntaVecinosTheme {
                LoginScreen(
                    login,
                    puerta,
                    onLoginValido = { loginValido = true },
                    onCrearCuenta = { abrioRegistro = true },
                    onOlvidoClave = { abrioRecuperar = true }
                )
            }
        }
    }

    @Test
    fun sinEscribirNadaIngresarMuestraLosDosErrores() {
        mostrarLogin()

        reglaCompose.onNodeWithText("Ingresar").performClick()

        reglaCompose.onNodeWithText("Escribe tu correo").assertIsDisplayed()
        reglaCompose.onNodeWithText("Escribe tu clave").assertIsDisplayed()
        assertFalse(loginValido)
    }

    @Test
    fun unCorreoSinFormatoMuestraElErrorDelCorreo() {
        mostrarLogin()

        reglaCompose.onNodeWithText("Correo").performTextInput("juan")
        reglaCompose.onNodeWithText("Clave").performTextInput("1234")
        reglaCompose.onNodeWithText("Ingresar").performClick()

        reglaCompose.onNodeWithText("Escribe un correo válido").assertIsDisplayed()
        assertFalse(loginValido)
    }

    @Test
    fun unaClaveCortaMuestraSuError() {
        mostrarLogin()

        reglaCompose.onNodeWithText("Correo").performTextInput("juan.perez@zaror.test")
        reglaCompose.onNodeWithText("Clave").performTextInput("12")
        reglaCompose.onNodeWithText("Ingresar").performClick()

        reglaCompose.onNodeWithText("La clave debe tener al menos 4 caracteres").assertIsDisplayed()
        assertFalse(loginValido)
    }

    @Test
    fun alEscribirDeNuevoElCorreoDesapareceSuError() {
        mostrarLogin()
        reglaCompose.onNodeWithText("Ingresar").performClick()
        reglaCompose.onNodeWithText("Escribe tu correo").assertIsDisplayed()

        reglaCompose.onNodeWithText("Correo").performTextInput("j")

        reglaCompose.onNodeWithText("Escribe tu correo").assertDoesNotExist()
    }

    @Test
    fun sieteToquesEnElTituloAbrenElAvisoDeActivarLaPuerta() {
        mostrarLogin()

        // El gesto secreto del modo puerta: 7 toques seguidos, con menos de 2 segundos entre uno y otro
        repeat(7) { reglaCompose.onNodeWithText("Inicia sesión").performClick() }

        reglaCompose.onNodeWithText("Activar modo puerta").assertIsDisplayed()
    }

    @Test
    fun losEnlacesDelLoginAbrenElRegistroYLaRecuperacion() {
        mostrarLogin()

        reglaCompose.onNodeWithText("Crear una cuenta").performClick()
        reglaCompose.onNodeWithText("Olvidé mi clave").performClick()

        assertTrue(abrioRegistro)
        assertTrue(abrioRecuperar)
        assertFalse(loginValido)
    }
}
