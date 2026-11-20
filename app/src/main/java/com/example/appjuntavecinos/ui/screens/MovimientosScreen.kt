package com.example.appjuntavecinos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appjuntavecinos.R
import com.example.appjuntavecinos.ui.components.estados.EstadoVacio
import com.example.appjuntavecinos.ui.components.tarjetas.AvisoInformativo
import com.example.appjuntavecinos.ui.components.tarjetas.TarjetaBlanca
import com.example.appjuntavecinos.utils.notificaciones.detalleMovimiento
import com.example.appjuntavecinos.utils.notificaciones.tituloMovimiento
import com.example.appjuntavecinos.viewmodel.AvisosViewModel

// La campana: todo lo que la Tesorería registró, editó o eliminó en los pagos, con el motivo.
// La ve toda la comunidad. El historial lo guarda el servidor y nadie puede borrarlo.
@Composable
fun MovimientosScreen(avisosViewModel: AvisosViewModel) {
    val movimientos by avisosViewModel.movimientos.collectAsState()

    // Al abrir la campana, el número rojo vuelve a 0
    LaunchedEffect(Unit) { avisosViewModel.marcarVistos() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Movimientos de la Tesorería", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        AvisoInformativo("Cada pago que se registra, edita o elimina queda aquí con su motivo. Nadie puede borrar este registro.")

        if (movimientos.isEmpty()) {
            EstadoVacio(R.drawable.ilus_sin_pagos, "Todavía no hay movimientos")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items(count = movimientos.size, key = { movimientos[it].id }) { indice ->
                    val cambio = movimientos[indice]
                    TarjetaBlanca(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tituloMovimiento(cambio), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(detalleMovimiento(cambio), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                cambio.fechaHora.replace("T", " ").take(16),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
