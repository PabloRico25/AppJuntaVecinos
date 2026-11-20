package com.example.appjuntavecinos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appjuntavecinos.R
import com.example.appjuntavecinos.ui.components.botones.BotonContorno
import com.example.appjuntavecinos.ui.components.botones.BotonJunta
import com.example.appjuntavecinos.ui.components.botones.BotonTexto
import com.example.appjuntavecinos.ui.components.botones.FilaCampoYBoton
import com.example.appjuntavecinos.ui.components.estados.BannerError
import com.example.appjuntavecinos.ui.components.estructura.MenuDesplegable
import com.example.appjuntavecinos.ui.components.imagenes.IconoDeError
import com.example.appjuntavecinos.ui.components.tarjetas.sacudirSiHayError
import com.example.appjuntavecinos.utils.formato.fechaParaMostrar
import com.example.appjuntavecinos.utils.reservas.HORA_APERTURA
import com.example.appjuntavecinos.utils.reservas.HORA_CIERRE
import com.example.appjuntavecinos.viewmodel.NuevaReservaViewModel

@Composable
fun NuevaReservaScreen(
    onReservaCreada: () -> Unit,
    viewModel: NuevaReservaViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    val dependencias by viewModel.dependencias.collectAsState()
    var mostrarCalendario by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // No visto en clase (lo integramos con permiso del docente): verticalScroll deja recorrer la pantalla hacia abajo.
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Nueva reserva", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text("La sede atiende todos los días de $HORA_APERTURA a $HORA_CIERRE")

        MenuDesplegable(
            etiqueta = "Dependencia",
            valor = estado.dependencia?.nombre ?: "",
            opciones = dependencias.map { it.nombre },
            onSeleccion = { viewModel.onDependenciaChange(dependencias[it]) },
            error = estado.errores.dependencia,
            modifier = Modifier.fillMaxWidth()
        )

        FilaCampoYBoton(
            campo = { modificador ->
                OutlinedTextField(
                    value = fechaParaMostrar(estado.fecha),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fecha") },
                    isError = estado.errores.fecha != null,
                    trailingIcon = { if (estado.errores.fecha != null) IconoDeError() },
                    supportingText = { estado.errores.fecha?.let { Text(it) } },
                    modifier = modificador.sacudirSiHayError(estado.errores.fecha)
                )
            },
            boton = { modificador ->
                BotonContorno(onClick = { mostrarCalendario = true }, modifier = modificador) {
                    Icon(painterResource(R.drawable.ic_nav_calendario), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Elegir fecha")
                }
            }
        )

        MenuDesplegable(
            etiqueta = "Hora de inicio",
            valor = estado.horaInicio,
            opciones = viewModel.horas,
            onSeleccion = { viewModel.onHoraInicioChange(viewModel.horas[it]) },
            error = estado.errores.horaInicio,
            modifier = Modifier.fillMaxWidth()
        )

        MenuDesplegable(
            etiqueta = "Hora de fin",
            valor = estado.horaFin,
            opciones = viewModel.horas,
            onSeleccion = { viewModel.onHoraFinChange(viewModel.horas[it]) },
            error = estado.errores.horaFin,
            modifier = Modifier.fillMaxWidth()
        )

        // No visto en clase: toggleable hace que tocar el texto también marque la casilla, y Role.Checkbox lo anuncia como casilla a un lector de pantalla.
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                value = estado.aceptaReglamento,
                role = Role.Checkbox,
                onValueChange = { viewModel.onReglamentoChange(it) }
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = estado.aceptaReglamento, onCheckedChange = null)
            Spacer(Modifier.width(12.dp))
            Text("Acepto el reglamento de la sede")
        }
        estado.errores.reglamento?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp)
            )
        }

        estado.errores.general?.let { BannerError(it) }

        BotonJunta(
            onClick = { viewModel.guardar(onReservaCreada) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Solicitar reserva")
        }
    }

    if (mostrarCalendario) {
        val calendario = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                BotonTexto(
                    onClick = {
                        viewModel.onFechaChange(calendario.selectedDateMillis)
                        mostrarCalendario = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                BotonTexto(onClick = { mostrarCalendario = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = calendario)
        }
    }
}