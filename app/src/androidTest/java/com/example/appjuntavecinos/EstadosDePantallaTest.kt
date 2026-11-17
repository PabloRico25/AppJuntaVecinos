package com.example.appjuntavecinos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appjuntavecinos.ui.components.estados.EstadoDeError
import com.example.appjuntavecinos.ui.screens.SesionVencidaScreen
import com.example.appjuntavecinos.ui.screens.SolicitudEnviadaScreen
import com.example.appjuntavecinos.ui.theme.AppJuntaVecinosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pantallas y estados que no dependen del servidor: se prueba lo que la persona ve y qué pasa al tocar el botón.
@RunWith(AndroidJUnit4::class)
class EstadosDePantallaTest {

    @get:Rule
    val reglaCompose = createComposeRule()

    @Test
    fun laSesionVencidaExplicaQuePasoYLlevaAIniciarSesion() {
        var toques = 0
        reglaCompose.setContent {
            AppJuntaVecinosTheme { SesionVencidaScreen(onIniciarSesion = { toques++ }) }
        }

        reglaCompose.onNodeWithText("Tu sesión venció").assertIsDisplayed()
        reglaCompose.onNodeWithText("Inicia sesión de nuevo").assertIsDisplayed()
        reglaCompose.onNodeWithText("Iniciar sesión").performClick()

        assertEquals(1, toques)
    }

    @Test
    fun laSolicitudEnviadaConfirmaQueQuedaPendienteYLlevaAMisReservas() {
        var toques = 0
        reglaCompose.setContent {
            AppJuntaVecinosTheme { SolicitudEnviadaScreen(onVerMisReservas = { toques++ }) }
        }

        reglaCompose.onNodeWithText("Solicitud enviada").assertIsDisplayed()
        reglaCompose.onNodeWithText("Pendiente").assertIsDisplayed()
        reglaCompose.onNodeWithText("Ver mis reservas").performClick()

        assertEquals(1, toques)
    }

    @Test
    fun unErrorConReintentarMuestraElBotonYAvisaAlTocarlo() {
        var reintentos = 0
        reglaCompose.setContent {
            AppJuntaVecinosTheme {
                // El mensaje se parte en título y explicación en el primer punto
                EstadoDeError(
                    mensaje = "El servidor no respondió. Intenta de nuevo en un momento",
                    onReintentar = { reintentos++ }
                )
            }
        }

        reglaCompose.onNodeWithText("El servidor no respondió").assertIsDisplayed()
        reglaCompose.onNodeWithText("Intenta de nuevo en un momento").assertIsDisplayed()
        reglaCompose.onNodeWithText("Reintentar").performClick()

        assertEquals(1, reintentos)
    }

    @Test
    fun unErrorSinReintentarNoLlevaBoton() {
        reglaCompose.setContent {
            AppJuntaVecinosTheme {
                EstadoDeError(mensaje = "El servidor no respondió. Intenta de nuevo en un momento")
            }
        }

        reglaCompose.onNodeWithText("El servidor no respondió").assertIsDisplayed()
        reglaCompose.onNodeWithText("Reintentar").assertDoesNotExist()
    }
}
