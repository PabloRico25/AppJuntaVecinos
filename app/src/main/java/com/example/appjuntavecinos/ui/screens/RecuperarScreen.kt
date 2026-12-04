package com.example.appjuntavecinos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.appjuntavecinos.ui.components.botones.BotonJunta
import com.example.appjuntavecinos.ui.components.formularios.CampoJunta
import com.example.appjuntavecinos.viewmodel.RecuperarViewModel

// Recuperar la clave en dos pasos. Como no hay correo real, el servidor (en modo demostración) devuelve el
// código y la pantalla lo muestra: en un sistema real llegaría al correo de la persona.
@Composable
fun RecuperarScreen(
    viewModel: RecuperarViewModel,
    onVolverAlLogin: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val teclado = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Recuperar clave", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        if (estado.listo) {
            Text("Tu clave se cambió. Ya puedes iniciar sesión con la clave nueva.")
            Spacer(Modifier.height(16.dp))
            BotonJunta(onClick = onVolverAlLogin, modifier = Modifier.fillMaxWidth()) { Text("Ir a iniciar sesión") }
        } else {
            if (!estado.codigoPedido) {
                Text("Escribe el correo de tu cuenta y te daremos un código para elegir una clave nueva.",
                    style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                CampoJunta(estado.correo, { viewModel.onCorreoChange(it) }, "Correo", estado.errores.correo,
                    tipoTeclado = KeyboardType.Email, imeAction = ImeAction.Done)
            } else {
                // Modo demostración: el servidor devuelve el código porque no envía correos
                Text(
                    if (estado.codigoDemo != null) "Modo demostración: tu código es ${estado.codigoDemo}"
                    else "Si el correo tiene una cuenta, se generó un código. Escríbelo aquí.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                CampoJunta(estado.codigo, { viewModel.onCodigoChange(it) }, "Código", estado.errores.codigo,
                    tipoTeclado = KeyboardType.Number)
                Spacer(Modifier.height(8.dp))
                CampoJunta(estado.claveNueva, { viewModel.onClaveNuevaChange(it) }, "Clave nueva", estado.errores.claveNueva,
                    esClave = true)
                Spacer(Modifier.height(8.dp))
                CampoJunta(estado.repetirClave, { viewModel.onRepetirClaveChange(it) }, "Repite la clave nueva",
                    estado.errores.repetirClave, imeAction = ImeAction.Done, esClave = true)
            }
            Spacer(Modifier.height(16.dp))

            estado.errores.general?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
            }

            BotonJunta(
                onClick = {
                    teclado?.hide()
                    if (estado.codigoPedido) viewModel.cambiarClave() else viewModel.pedirCodigo()
                },
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (estado.codigoPedido) "Cambiar clave" else "Pedir código")
                }
            }
            if (estado.codigoPedido) {
                TextButton(onClick = { viewModel.reiniciar() }) { Text("Usar otro correo") }
            }
            TextButton(onClick = onVolverAlLogin) { Text("Volver") }
        }
    }
}
