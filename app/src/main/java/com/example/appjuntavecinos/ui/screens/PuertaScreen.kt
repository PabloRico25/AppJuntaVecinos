package com.example.appjuntavecinos.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.appjuntavecinos.R
import com.example.appjuntavecinos.ui.components.botones.BotonTexto
import com.example.appjuntavecinos.ui.components.estados.EstadoCompleto
import com.example.appjuntavecinos.ui.components.estados.IlustracionDeKit
import com.example.appjuntavecinos.ui.components.imagenes.IconoDeError
import com.example.appjuntavecinos.ui.components.imagenes.IndicadorDeCarga
import com.example.appjuntavecinos.ui.components.imagenes.MarcoDeLecturaQr
import com.example.appjuntavecinos.ui.components.puerta.LectorQrFrontal
import com.example.appjuntavecinos.ui.components.puerta.ResultadoDePuerta
import com.example.appjuntavecinos.ui.components.tarjetas.sacudirSiHayError
import com.example.appjuntavecinos.viewmodel.PuertaViewModel
import kotlinx.coroutines.delay

@Composable
fun PuertaScreen(
    viewModel: PuertaViewModel
) {
    val salaId by viewModel.salaId.collectAsState()
    val dependencias by viewModel.dependencias.collectAsState()
    val resultado by viewModel.resultado.collectAsState()
    val validando by viewModel.validando.collectAsState()
    val contexto = LocalContext.current
    val vista = LocalView.current


    var toques by remember { mutableIntStateOf(0) }
    var ultimoToque by remember { mutableLongStateOf(0L) }
    var mostrarSalida by remember { mutableStateOf(false) }
    var claveSalida by remember { mutableStateOf("") }
    var errorSalida by remember { mutableStateOf<String?>(null) }


    var tienePermiso by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    // Si el permiso se negó y el sistema ya no vuelve a preguntar (pasa al negarlo dos veces), pedirlo de nuevo no hace
    // nada: lo único posible es que la persona lo active a mano en los ajustes de la app.
    var soloEnAjustes by remember { mutableStateOf(false) }

    val pedirPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        tienePermiso = concedido
        if (!concedido) {
            // No visto en clase: shouldShowRequestPermissionRationale es false cuando el sistema ya no mostrará el aviso.
            soloEnAjustes = (contexto as? Activity)?.let {
                !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } ?: false
        }
    }

    // Al volver a la app (por ejemplo desde los ajustes) se vuelve a mirar el permiso, para que la cámara se abra sola
    // si ahora sí está concedido. Sin esto, la pantalla seguía diciendo "sin permiso".
    val ciclo = (contexto as? LifecycleOwner)?.lifecycle
    DisposableEffect(ciclo) {
        val vigilante = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                tienePermiso = ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
            }
        }
        ciclo?.addObserver(vigilante)
        onDispose { ciclo?.removeObserver(vigilante) }
    }


    LaunchedEffect(Unit) {
        viewModel.cargarDependencias()
        if (!tienePermiso) {
            pedirPermiso.launch(Manifest.permission.CAMERA)
        }
    }


    // No visto en clase (lo integramos con permiso del docente): keepScreenOn mantiene la pantalla encendida.
    DisposableEffect(Unit) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }


    // No visto en clase (lo integramos con permiso del docente): BackHandler bloquea el botón atrás.
    BackHandler(enabled = true) { }


    LaunchedEffect(resultado) {
        if (resultado != null) {
            delay(4000)
            viewModel.limpiarResultado()
        }
    }

    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "Acerque su QR",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    val ahora = System.currentTimeMillis()

                    toques = if (ahora - ultimoToque > 2000) 1 else toques + 1
                    ultimoToque = ahora
                    if (toques >= 7) {
                        toques = 0
                        claveSalida = ""
                        errorSalida = null
                        mostrarSalida = true
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Puerta: " + (dependencias.firstOrNull { it.id == salaId }?.nombre ?: ""),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(24.dp))

            if (tienePermiso) {

                Box(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    LectorQrFrontal(
                        activo = resultado == null,
                        onQrLeido = { texto -> viewModel.validar(texto) },
                        modifier = Modifier.fillMaxSize()
                    )
                    // El marco con la línea que sube y baja: se ve mientras la puerta espera un QR
                    if (resultado == null && !validando) {
                        MarcoDeLecturaQr(modifier = Modifier.fillMaxSize())
                    }
                }
            } else {

                EstadoCompleto(
                    icono = { IlustracionDeKit(R.drawable.ilus_camara_sin_permiso) },
                    titulo = "Sin permiso de cámara",
                    mensaje = if (soloEnAjustes) "La puerta necesita la cámara para leer los códigos QR. Actívala en Permisos, Cámara."
                              else "La puerta necesita la cámara para leer los códigos QR.",
                    textoBoton = if (soloEnAjustes) "Abrir ajustes de la app" else "Dar permiso de cámara",
                    iconoBoton = null,
                    circulo = false,
                    onBoton = {
                        if (soloEnAjustes) {
                            contexto.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null))
                            )
                        } else {
                            pedirPermiso.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
            }
        }


        // Mientras el servidor revisa el QR, la casa de la marca se muestra encima de todo
        if (validando && resultado == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IndicadorDeCarga(tamano = 160.dp)
            }
        }

        resultado?.let { r ->
            ResultadoDePuerta(resultado = r, onToque = { viewModel.limpiarResultado() })
        }
    }


    if (mostrarSalida) {
        AlertDialog(
            onDismissRequest = { mostrarSalida = false },
            title = { Text("Salir del modo puerta") },
            text = {
                Column {
                    Text("Escribe la clave que se eligió al activarlo.")
                    OutlinedTextField(
                        value = claveSalida,
                        onValueChange = {
                            claveSalida = it
                            errorSalida = null
                        },
                        label = { Text("Clave") },
                        singleLine = true,
                        isError = errorSalida != null,
                        trailingIcon = { if (errorSalida != null) IconoDeError() },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            .sacudirSiHayError(errorSalida)
                    )
                    errorSalida?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                BotonTexto(
                    onClick = {
                        viewModel.desactivar(claveSalida) { correcta ->
                            if (correcta) {
                                mostrarSalida = false
                            } else {
                                errorSalida = "Clave incorrecta"
                            }
                        }
                    }
                ) {
                    Text("Salir")
                }
            },
            dismissButton = {
                BotonTexto(onClick = { mostrarSalida = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
