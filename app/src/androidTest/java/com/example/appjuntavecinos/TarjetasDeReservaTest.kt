package com.example.appjuntavecinos

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appjuntavecinos.ui.components.tarjetas.EtiquetaEstado
import com.example.appjuntavecinos.ui.components.tarjetas.TarjetaReserva
import com.example.appjuntavecinos.ui.theme.AppJuntaVecinosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// El estado de una reserva se dice con ícono y texto, además del color. Estas pruebas comprueban el texto.
@RunWith(AndroidJUnit4::class)
class TarjetasDeReservaTest {

    @get:Rule
    val reglaCompose = createComposeRule()

    @Test
    fun laEtiquetaMuestraSuTextoEnCadaEstado() {
        reglaCompose.setContent {
            AppJuntaVecinosTheme {
                Column {
                    EtiquetaEstado("PENDIENTE", "Pendiente")
                    EtiquetaEstado("CONFIRMADA", "Confirmada")
                    EtiquetaEstado("RECHAZADA", "Rechazada")
                    EtiquetaEstado("CANCELADA", "Cancelada")
                }
            }
        }

        reglaCompose.onNodeWithText("Pendiente").assertIsDisplayed()
        reglaCompose.onNodeWithText("Confirmada").assertIsDisplayed()
        reglaCompose.onNodeWithText("Rechazada").assertIsDisplayed()
        reglaCompose.onNodeWithText("Cancelada").assertIsDisplayed()
    }

    @Test
    fun laTarjetaDeReservaMuestraSusDatosYAvisaAlTocarla() {
        var toques = 0
        reglaCompose.setContent {
            AppJuntaVecinosTheme {
                TarjetaReserva(
                    nombre = "Salón Principal",
                    detalle = "25-11-2026, de 18:00 a 21:00",
                    estado = "CONFIRMADA",
                    textoEstado = "Confirmada",
                    onClick = { toques++ }
                )
            }
        }

        reglaCompose.onNodeWithText("Salón Principal").assertIsDisplayed()
        reglaCompose.onNodeWithText("25-11-2026, de 18:00 a 21:00").assertIsDisplayed()
        reglaCompose.onNodeWithText("Confirmada").assertIsDisplayed()
        reglaCompose.onNodeWithText("Salón Principal").performClick()

        assertEquals(1, toques)
    }
}
