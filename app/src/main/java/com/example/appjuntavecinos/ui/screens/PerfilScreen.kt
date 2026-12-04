package com.example.appjuntavecinos.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.appjuntavecinos.data.model.UsuarioEntity
import com.example.appjuntavecinos.ui.components.botones.BotonJunta
import com.example.appjuntavecinos.ui.components.formularios.CampoJunta
import com.example.appjuntavecinos.utils.formato.nombreDelCargo
import com.example.appjuntavecinos.viewmodel.PerfilViewModel

// Modificación de perfil: nombre y correo se pueden cambiar; el rol y el cargo solo se muestran.
@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    usuario: UsuarioEntity?,
    onGuardado: (UsuarioEntity) -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val teclado = LocalSoftwareKeyboardController.current

    // Al abrir la pantalla se rellenan los campos con los datos de la sesión
    LaunchedEffect(usuario?.id) {
        usuario?.let { viewModel.cargar(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Mi perfil", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Tu rol: ${nombreDelCargo(usuario?.cargo)}", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))

        CampoJunta(estado.nombre, { viewModel.onNombreChange(it) }, "Nombre completo", estado.errores.nombre)
        Spacer(Modifier.height(8.dp))
        CampoJunta(estado.correo, { viewModel.onCorreoChange(it) }, "Correo", estado.errores.correo,
            tipoTeclado = KeyboardType.Email, imeAction = ImeAction.Done)
        Spacer(Modifier.height(16.dp))

        estado.errores.general?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }
        if (estado.guardado) {
            Text("Cambios guardados", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }

        BotonJunta(
            onClick = {
                teclado?.hide()
                viewModel.guardar(onGuardado)
            },
            enabled = !estado.cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (estado.cargando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Guardar cambios")
            }
        }
    }
}
