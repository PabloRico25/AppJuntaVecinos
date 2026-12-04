package com.example.appjuntavecinos.ui.components.formularios

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.appjuntavecinos.ui.components.imagenes.IconoDeError
import com.example.appjuntavecinos.ui.components.tarjetas.sacudirSiHayError

// Un campo de texto con su error debajo, el mismo que usa el login: así el registro, el perfil y la
// recuperación de clave se ven y se comportan igual. Se separó para no repetir 15 líneas por cada campo.
@Composable
fun CampoJunta(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    error: String?,
    modifier: Modifier = Modifier,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    esClave: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        // No visto en clase: VisualTransformation.None es "no cambiar nada" (PasswordVisualTransformation sí se vio en el login).
        visualTransformation = if (esClave) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado, imeAction = imeAction),
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        trailingIcon = { if (error != null) IconoDeError() },
        modifier = modifier.fillMaxWidth().sacudirSiHayError(error)
    )
}
