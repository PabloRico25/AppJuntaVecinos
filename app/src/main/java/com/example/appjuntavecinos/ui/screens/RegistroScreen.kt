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
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.ui.components.botones.BotonJunta
import com.example.appjuntavecinos.ui.components.formularios.CampoJunta
import com.example.appjuntavecinos.viewmodel.RegistroViewModel

// Pantalla para crear una cuenta de vecino. Al terminar entrega el usuario nuevo y la app lo deja con la sesión abierta.
@Composable
fun RegistroScreen(
    viewModel: RegistroViewModel,
    onRegistrado: (UsuarioEntity) -> Unit,
    onVolverAlLogin: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val teclado = LocalSoftwareKeyboardController.current
    fun enviar() {
        teclado?.hide()
        viewModel.registrar(onRegistrado)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Las cuentas nuevas son de vecino. Datos ficticios.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(24.dp))

        CampoJunta(estado.nombre, { viewModel.onNombreChange(it) }, "Nombre completo", estado.errores.nombre)
        Spacer(Modifier.height(8.dp))
        CampoJunta(estado.correo, { viewModel.onCorreoChange(it) }, "Correo", estado.errores.correo,
            tipoTeclado = KeyboardType.Email)
        Spacer(Modifier.height(8.dp))
        CampoJunta(estado.clave, { viewModel.onClaveChange(it) }, "Clave", estado.errores.clave, esClave = true)
        Spacer(Modifier.height(8.dp))
        CampoJunta(estado.repetirClave, { viewModel.onRepetirClaveChange(it) }, "Repite la clave",
            estado.errores.repetirClave, imeAction = ImeAction.Done, esClave = true)
        Spacer(Modifier.height(16.dp))

        estado.errores.general?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        BotonJunta(
            onClick = { enviar() },
            enabled = !estado.cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (estado.cargando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Crear cuenta")
            }
        }
        TextButton(onClick = onVolverAlLogin) { Text("Ya tengo cuenta") }
    }
}
