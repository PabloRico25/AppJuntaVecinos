package com.example.appjuntavecinos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appjuntavecinos.ui.components.botones.FilaCampoYBoton
import com.example.appjuntavecinos.ui.theme.AppJuntaVecinosTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Con la letra del teléfono muy grande, el botón "Elegir fecha" pasa debajo del campo en lugar de ir a su lado.
// Se comprueba midiendo dónde queda cada pieza. Es la prueba del error que se encontró en un teléfono real:
// el campo quedaba tan angosto que partía "Fecha" letra por letra.
@RunWith(AndroidJUnit4::class)
class FilaCampoYBotonTest {

    @get:Rule
    val reglaCompose = createComposeRule()

    // No visto en clase: Density(...) permite simular el tamaño de letra que la persona elige en los ajustes.
    private fun mostrar(tamanoDeLetra: Float) {
        reglaCompose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, tamanoDeLetra)) {
                AppJuntaVecinosTheme {
                    FilaCampoYBoton(
                        campo = { modificador -> Box(modificador.height(56.dp).testTag("campo")) },
                        boton = { modificador -> Box(modificador.height(40.dp).width(120.dp).testTag("boton")) }
                    )
                }
            }
        }
    }

    @Test
    fun conLetraNormalElBotonVaAlLadoDelCampo() {
        mostrar(tamanoDeLetra = 1f)

        // No visto en clase: getBoundsInRoot devuelve el rectángulo que ocupa un elemento en la pantalla.
        val campo = reglaCompose.onNodeWithTag("campo").getBoundsInRoot()
        val boton = reglaCompose.onNodeWithTag("boton").getBoundsInRoot()

        assertTrue("El botón debe quedar a la derecha del campo", boton.left >= campo.right)
    }

    @Test
    fun conLetraMuyGrandeElBotonPasaDebajoDelCampo() {
        mostrar(tamanoDeLetra = 2f)

        val campo = reglaCompose.onNodeWithTag("campo").getBoundsInRoot()
        val boton = reglaCompose.onNodeWithTag("boton").getBoundsInRoot()

        assertTrue("El botón debe quedar debajo del campo", boton.top >= campo.bottom)
    }
}
