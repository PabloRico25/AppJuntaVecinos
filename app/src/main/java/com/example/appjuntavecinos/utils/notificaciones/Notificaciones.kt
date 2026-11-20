package com.example.appjuntavecinos.utils.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.appjuntavecinos.MainActivity
import com.example.appjuntavecinos.R

// No visto en clase: notificaciones locales de Android. La propuesta del docente las pide para los cambios de
// estado de una reserva y permite que sean locales. No llegan si la app está cerrada del todo.

private const val CANAL_RESERVAS = "reservas"

// Desde Android 8 cada notificación pertenece a un canal, que el usuario puede silenciar en Ajustes.
// Importancia alta: el aviso aparece arriba de la pantalla aunque el teléfono esté en otra app.
fun crearCanalDeAvisos(contexto: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val canal = NotificationChannel(CANAL_RESERVAS, "Reservas y pagos", NotificationManager.IMPORTANCE_HIGH)
    canal.description = "Solicitudes nuevas, confirmaciones, rechazos y pagos"
    contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
}

// Desde Android 13 mostrar notificaciones requiere el permiso POST_NOTIFICATIONS
fun puedeNotificar(contexto: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

// Al tocar el aviso se vuelve a la app abierta, con la misma sesión
@SuppressLint("MissingPermission") // el permiso se revisa con puedeNotificar
fun mostrarAviso(contexto: Context, aviso: Aviso) {
    if (!puedeNotificar(contexto)) return
    val abrirApp = Intent(contexto, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val alTocar = PendingIntent.getActivity(
        contexto, aviso.id, abrirApp, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val notificacion = NotificationCompat.Builder(contexto, CANAL_RESERVAS)
        .setSmallIcon(R.drawable.ic_nav_calendario)
        .setContentTitle(aviso.titulo)
        .setContentText(aviso.texto)
        .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(alTocar)
        .build()
    NotificationManagerCompat.from(contexto).notify(aviso.id, notificacion)
}
