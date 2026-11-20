package com.example.appjuntavecinos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appjuntavecinos.ui.components.puerta.ResultadoDePuerta
import com.example.appjuntavecinos.ui.theme.AppJuntaVecinosTheme
import com.example.appjuntavecinos.utils.puerta.EstadoPuerta
import com.example.appjuntavecinos.utils.puerta.MotivoPuerta
import com.example.appjuntavecinos.utils.puerta.ResultadoPuerta
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Lo que muestra la puerta después de leer un código. El estado no va solo en el color: lleva un texto, y eso es lo
// que se comprueba aquí.
@RunWith(AndroidJUnit4::class)
class ResultadoDePuertaTest {

    @get:Rule
    val reglaCompose = createComposeRule()

    private fun mostrar(resultado: ResultadoPuerta, alTocar: () -> Unit = {}) {
        reglaCompose.setContent {
            AppJuntaVecinosTheme { ResultadoDePuerta(resultado, onToque = alTocar) }
        }
    }

    @Test
    fun unaPuertaQueAbreMuestraPuertaAbiertaYElNombreDelVecino() {
        mostrar(ResultadoPuerta(EstadoPuerta.ABIERTA, "Bienvenido/a, María Torres", reservaId = 7))

        reglaCompose.onNodeWithText("Puerta abierta").assertIsDisplayed()
        reglaCompose.onNodeWithText("Bienvenido/a, María Torres").assertIsDisplayed()
    }

    @Test
    fun unaPuertaQueNoAbreMuestraPuertaCerradaYElMotivo() {
        mostrar(
            ResultadoPuerta(EstadoPuerta.CERRADA, "Este código ya se usó", motivo = MotivoPuerta.YA_USADO)
        )

        reglaCompose.onNodeWithText("Puerta cerrada").assertIsDisplayed()
        reglaCompose.onNodeWithText("Este código ya se usó").assertIsDisplayed()
    }

    @Test
    fun tocarElResultadoAvisaParaCerrarlo() {
        var toques = 0
        mostrar(ResultadoPuerta(EstadoPuerta.ABIERTA, "Bienvenido/a, Juan Pérez")) { toques++ }

        reglaCompose.onNodeWithText("Puerta abierta").performClick()

        assertEquals(1, toques)
    }
}
