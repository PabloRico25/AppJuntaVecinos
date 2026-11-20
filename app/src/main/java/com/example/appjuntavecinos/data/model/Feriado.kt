package com.example.appjuntavecinos.data.model

// Un feriado tal como lo entrega la API externa Nager.Date. Solo se leen los campos que usa la app.
// global = false significa que el feriado es solo de algunas regiones (por ejemplo, Arica).
data class Feriado(
    val date: String,
    val localName: String,
    val global: Boolean = true
)
