package com.example.appjuntavecinos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appjuntavecinos.R
import com.example.appjuntavecinos.data.model.PagoEntity
import com.example.appjuntavecinos.ui.components.botones.BotonJunta
import com.example.appjuntavecinos.ui.components.botones.BotonTexto
import com.example.appjuntavecinos.ui.components.estados.EstadoVacio
import com.example.appjuntavecinos.ui.components.estructura.ActualizarAlVolver
import com.example.appjuntavecinos.ui.components.tarjetas.AvisoInformativo
import com.example.appjuntavecinos.ui.components.tarjetas.FichaIcono
import com.example.appjuntavecinos.ui.components.tarjetas.TarjetaBlanca
import com.example.appjuntavecinos.ui.components.tarjetas.aparecerEscalonado
import com.example.appjuntavecinos.ui.theme.JuntaTheme
import com.example.appjuntavecinos.utils.formato.fechaParaMostrar
import com.example.appjuntavecinos.viewmodel.PagosViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PagosScreen(
    puedeRegistrar: Boolean,
    onRegistrarPago: () -> Unit,
    onAviso: (String) -> Unit,
    viewModel: PagosViewModel = viewModel()
) {
    ActualizarAlVolver { viewModel.actualizar() }
    val pagos by viewModel.pagos.collectAsState(initial = emptyList())
    val reservasPorCobrar by viewModel.reservasPorCobrar.collectAsState(initial = emptyList())
    val dependencias by viewModel.dependencias.collectAsState()
    val usuarios by viewModel.usuarios.collectAsState()
    // El pago que se está editando o por eliminar; null mientras no hay diálogo abierto
    var pagoEditando by remember { mutableStateOf<PagoEntity?>(null) }
    var pagoEliminando by remember { mutableStateOf<PagoEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Pagos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)

        if (puedeRegistrar) {
            BotonJunta(
                onClick = onRegistrarPago,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar pago")
            }
        } else {
            AvisoInformativo("Solo la Tesorería puede registrar pagos.")
        }


        if (reservasPorCobrar.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = JuntaTheme.colores.avisoContenedor,
                    contentColor = JuntaTheme.colores.sobreAviso
                ),
                border = BorderStroke(1.dp, JuntaTheme.colores.sobreAviso.copy(alpha = 0.25f))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    FichaIcono(color = JuntaTheme.colores.sobreAviso.copy(alpha = 0.15f)) {
                        Icon(painterResource(R.drawable.ic_reloj), contentDescription = null)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Por cobrar", style = MaterialTheme.typography.bodySmall)
                        reservasPorCobrar.forEach { reserva ->
                            val nombreVecino = usuarios.firstOrNull { it.id == reserva.vecinoId }?.nombre ?: ""
                            val nombreSala = dependencias.firstOrNull { it.id == reserva.dependenciaId }?.nombre ?: ""
                            Text(
                                "$nombreVecino, $nombreSala, ${fechaParaMostrar(reserva.fecha)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        if (pagos.isEmpty()) {
            EstadoVacio(R.drawable.ilus_sin_pagos, "Todavía no hay pagos registrados")
        } else {
            // No visto en clase: rememberLazyListState y scrollToItem. Si llega un pago más nuevo, la lista sube al primero. Sin esto LazyColumn mantiene a la vista el que
            // estaba arriba y el nuevo queda escondido sobre él.
            val estadoLista = rememberLazyListState()
            LaunchedEffect(pagos.first().id) { estadoLista.scrollToItem(0) }
            LazyColumn(
                state = estadoLista,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(count = pagos.size, key = { indice -> pagos[indice].id }) { indice ->
                    val pago = pagos[indice]
                    TarjetaBlanca(modifier = Modifier.fillMaxWidth().aparecerEscalonado(indice)) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FichaIcono {
                                if (pago.tipo == "ARRIENDO") Icon(Icons.Filled.Home, contentDescription = null)
                                else Icon(painterResource(R.drawable.ic_documento), contentDescription = null)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(etiquetaPago(pago), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                Text("${formatoPesos(pago.monto)}, ${fechaParaMostrar(pago.fecha)}", style = MaterialTheme.typography.bodyMedium)
                                if (pago.reservaId != null) {
                                    Text("Reserva N° ${pago.reservaId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (pago.descripcion.isNotBlank()) {
                                    Text(pago.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (pago.comprobanteUri != null) {
                                    Text("Comprobante adjunto", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                // Solo Tesorería corrige o elimina; el servidor lo vuelve a revisar
                                if (puedeRegistrar) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        BotonTexto(onClick = { pagoEditando = pago }) { Text("Editar") }
                                        BotonTexto(onClick = { pagoEliminando = pago }) {
                                            Text("Eliminar", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pagoEditando?.let { pago ->
        EditarPagoDialog(
            pago = pago,
            errorMonto = viewModel::errorMonto,
            errorMotivo = viewModel::errorMotivo,
            onCancelar = { pagoEditando = null },
            onGuardar = { monto, descripcion, motivo ->
                pagoEditando = null
                viewModel.editar(pago, monto, descripcion, motivo, puedeRegistrar, onAviso)
            }
        )
    }

    pagoEliminando?.let { pago ->
        var motivo by remember(pago.id) { mutableStateOf("") }
        var errorMotivo by remember(pago.id) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { pagoEliminando = null },
            title = { Text("Eliminar pago") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Se eliminará el pago de ${formatoPesos(pago.monto)} del ${fechaParaMostrar(pago.fecha)}. " +
                            if (pago.tipo == "ARRIENDO") "La reserva volverá a quedar por cobrar." else "No se puede deshacer."
                    )
                    CampoMotivo(motivo, errorMotivo) {
                        motivo = it
                        errorMotivo = null
                    }
                }
            },
            confirmButton = {
                BotonTexto(onClick = {
                    errorMotivo = viewModel.errorMotivo(motivo)
                    if (errorMotivo == null) {
                        pagoEliminando = null
                        viewModel.eliminar(pago, motivo, puedeRegistrar, onAviso)
                    }
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                BotonTexto(onClick = { pagoEliminando = null }) { Text("Cancelar") }
            }
        )
    }
}

// El motivo de una edición o eliminación. Toda la comunidad lo verá en la campana.
@Composable
private fun CampoMotivo(valor: String, error: String?, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = { if (it.length <= 200) onCambio(it) },
        label = { Text("Motivo del cambio") },
        isError = error != null,
        supportingText = { Text(error ?: "Lo verán todos los vecinos") }
    )
}

// Corrige el monto y la descripción de un pago. El tipo, la reserva y la fecha no cambian.
@Composable
private fun EditarPagoDialog(
    pago: PagoEntity,
    errorMonto: (String) -> String?,
    errorMotivo: (String) -> String?,
    onCancelar: () -> Unit,
    onGuardar: (monto: String, descripcion: String, motivo: String) -> Unit
) {
    var monto by remember { mutableStateOf(pago.monto.toString()) }
    var descripcion by remember { mutableStateOf(pago.descripcion) }
    var motivo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var errorDelMotivo by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Editar pago") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${etiquetaPago(pago)}, ${fechaParaMostrar(pago.fecha)}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = monto,
                    onValueChange = {
                        if (it.length <= 9 && it.all { c -> c.isDigit() }) monto = it
                        error = null
                    },
                    label = { Text("Monto") },
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { if (it.length <= 200) descripcion = it },
                    label = { Text("Descripción") }
                )
                CampoMotivo(motivo, errorDelMotivo) {
                    motivo = it
                    errorDelMotivo = null
                }
            }
        },
        confirmButton = {
            BotonTexto(onClick = {
                error = errorMonto(monto)
                errorDelMotivo = errorMotivo(motivo)
                if (error == null && errorDelMotivo == null) onGuardar(monto, descripcion, motivo)
            }) { Text("Guardar") }
        },
        dismissButton = {
            BotonTexto(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

private fun etiquetaPago(pago: PagoEntity): String {
    return if (pago.tipo == "ARRIENDO") {
        "Arriendo"
    } else {
        "Consumo básico: ${pago.categoria.lowercase().replaceFirstChar { it.uppercase() }}"
    }
}

fun formatoPesos(monto: Int): String {
    return "$" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(monto)
}