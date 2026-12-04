package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    itemId: Int,
    mision: Item?,
    xpDisponibleUsuario: Int,
    onVictoriaJefe: (Item, Int) -> Unit,
    onApuestaPerdida: (Int) -> Unit,
    onCompletarSinBatalla: (Item) -> Unit,
    onReabrirMision: (Item) -> Unit,
    onEditarMision: (Int) -> Unit,
    onEliminarMision: (Item) -> Unit,
    onVolver: () -> Unit
) {
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }

    // Parametros del Jefe segun dificultad
    val hpMaximo = remember(mision?.dificultad) {
        when {
            mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> 300
            mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> 200
            else -> 100
        }
    }

    val monedasBotin = remember(mision?.dificultad) {
        when {
            mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> 100
            mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> 60
            else -> 30
        }
    }

    // Opciones de duracion y apuesta
    val opcionesDuracion = listOf(
        "10 seg (Demo)" to 10,
        "15 min" to 15 * 60,
        "25 min" to 25 * 60
    )
    val opcionesApuesta = listOf(0, 50, 100)

    var duracionSeleccionadaSeg by remember { mutableStateOf(10) }
    var segundosRestantes by remember { mutableStateOf(10) }
    var hpActual by remember(hpMaximo) { mutableStateOf(hpMaximo) }
    var apuestaSeleccionada by remember { mutableStateOf(0) }
    var batallaActiva by remember { mutableStateOf(false) }
    var mensajeContraataque by remember { mutableStateOf<String?>(null) }

    // Anti-distraccion: si el usuario sale de la app durante la batalla, el jefe contraataca
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && batallaActiva) {
                batallaActiva = false
                val recuperacion = (hpMaximo * 0.25f).toInt()
                hpActual = (hpActual + recuperacion).coerceAtMost(hpMaximo)
                segundosRestantes = ((hpActual.toFloat() / hpMaximo.toFloat()) * duracionSeleccionadaSeg)
                    .toInt()
                    .coerceAtLeast(1)

                if (apuestaSeleccionada > 0) {
                    val montoPerdido = apuestaSeleccionada
                    apuestaSeleccionada = 0
                    onApuestaPerdida(montoPerdido)
                    mensajeContraataque = "Saliste de la aplicación. El jefe contraatacó recuperando +$recuperacion HP y perdiste tu apuesta de $montoPerdido XP."
                } else {
                    mensajeContraataque = "Saliste de la aplicación. El jefe contraatacó y recuperó +$recuperacion HP."
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Ciclo de batalla: inflige daño constante cada segundo de enfoque
    LaunchedEffect(batallaActiva) {
        while (batallaActiva && segundosRestantes > 0) {
            delay(1000L)
            segundosRestantes--
            hpActual = ((segundosRestantes.toFloat() / duracionSeleccionadaSeg.toFloat()) * hpMaximo)
                .toInt()
                .coerceAtLeast(0)
        }
        if (batallaActiva && segundosRestantes == 0 && mision != null && !mision.completada) {
            batallaActiva = false
            hpActual = 0
            onVictoriaJefe(mision, apuestaSeleccionada)
        }
    }

    if (mostrarDialogoEliminar && mision != null) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            title = { Text("Eliminar Misión", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Seguro que deseas eliminar \"${mision.titulo}\" de la base de datos? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoEliminar = false
                        onEliminarMision(mision)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { mostrarDialogoEliminar = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        containerColor = SurfaceBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite),
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Detalle de Misión #$itemId",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (mision != null) {
                // Tarjeta de datos de la mision
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ID #${mision.id} • ${mision.asignatura.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudyPurplePrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StudyAmberSoft
                            ) {
                                Text(
                                    text = "+${mision.recompensaXp} XP",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RankGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = mision.titulo,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(text = "Dificultad: ${mision.dificultad}", color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Fecha límite: ${mision.fechaEntrega}", color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (mision.completada) "Estado actual: Completada" else "Estado actual: Pendiente",
                            fontWeight = FontWeight.SemiBold,
                            color = if (mision.completada) StatusSuccess else StudyPurplePrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Descripción del encargo:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mision.descripcion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                // Mecanica 1 y 2: Arena de Batalla contra Jefe + Apuesta de Honor
                if (!mision.completada) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.5.dp, StudyPurplePrimary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = StudyPurplePrimary
                                )
                                Text(
                                    text = "Batalla contra el Jefe",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }

                            Text(
                                text = "Mantente enfocado sin salir de Lore para reducir la vida del jefe a cero. Botín por victoria: +${mision.recompensaXp} XP, 1 Llave de Cofre y +$monedasBotin Monedas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            // Barra de HP del Jefe
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "HP del Jefe",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusError
                                )
                                Text(
                                    text = "$hpActual / $hpMaximo HP",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { hpActual.toFloat() / hpMaximo.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = StatusError,
                                trackColor = StatusErrorSoft
                            )

                            val minutos = segundosRestantes / 60
                            val segs = segundosRestantes % 60
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format("%02d:%02d", minutos, segs),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StudyPurplePrimary
                                )
                            }

                            // Selector de duracion
                            Text(
                                text = "Duración de la sesión:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                opcionesDuracion.forEach { (etiqueta, segundos) ->
                                    FilterChip(
                                        selected = duracionSeleccionadaSeg == segundos,
                                        enabled = !batallaActiva,
                                        onClick = {
                                            duracionSeleccionadaSeg = segundos
                                            segundosRestantes = segundos
                                            hpActual = hpMaximo
                                            mensajeContraataque = null
                                        },
                                        label = {
                                            Text(
                                                text = etiqueta,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = StudyPurplePrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Selector de Apuesta de Honor
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = RankGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Apuesta de Honor (gana el doble o piérdelo al salir):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                opcionesApuesta.forEach { monto ->
                                    val puedeApostar = monto == 0 || xpDisponibleUsuario >= monto
                                    FilterChip(
                                        selected = apuestaSeleccionada == monto,
                                        enabled = !batallaActiva && puedeApostar,
                                        onClick = { apuestaSeleccionada = monto },
                                        label = {
                                            Text(
                                                text = if (monto == 0) "Sin apuesta" else "$monto XP",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = StudyAmberAccent,
                                            selectedLabelColor = TextPrimary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (xpDisponibleUsuario < 50) {
                                Text(
                                    text = "Tienes $xpDisponibleUsuario XP. Completa una misión para desbloquear apuestas de 50 o 100 XP.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }

                            if (mensajeContraataque != null) {
                                Surface(
                                    color = StatusErrorSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = StatusError,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = mensajeContraataque ?: "",
                                            color = StatusError,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        mensajeContraataque = null
                                        batallaActiva = !batallaActiva
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (batallaActiva) StudyAmberAccent else StudyPurplePrimary,
                                        contentColor = if (batallaActiva) TextPrimary else Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (batallaActiva) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (batallaActiva) "Pausar Batalla" else "Iniciar Batalla",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        batallaActiva = false
                                        mensajeContraataque = null
                                        segundosRestantes = duracionSeleccionadaSeg
                                        hpActual = hpMaximo
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reiniciar")
                                }
                            }
                        }
                    }

                    // Opcion secundaria sin batalla
                    OutlinedButton(
                        onClick = {
                            batallaActiva = false
                            onCompletarSinBatalla(mision)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Completar sin Batalla (40% XP, sin llave ni monedas)")
                    }
                } else {
                    // Resumen de victoria o completado
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StatusSuccessSoft),
                        border = BorderStroke(1.dp, StatusSuccess),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (mision.jefeDerrotado) {
                                    "Jefe derrotado: +${mision.xpOtorgada} XP acreditados"
                                } else {
                                    "Misión completada sin batalla: +${mision.xpOtorgada} XP acreditados"
                                },
                                color = StatusSuccess,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (mision.jefeDerrotado) {
                                    "Botín recibido: 1 Llave de Cofre y +$monedasBotin Monedas. Abre tu cofre en el Santuario del Héroe."
                                } else {
                                    "No se otorgaron llaves ni monedas por omitir la batalla de enfoque."
                                },
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = { onReabrirMision(mision) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextSecondary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Marcar como Pendiente", fontWeight = FontWeight.Bold)
                    }
                }

                // Acciones CRUD (Editar / Eliminar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onEditarMision(mision.id) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, StudyPurplePrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = StudyPurplePrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Editar", color = StudyPurplePrimary, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { mostrarDialogoEliminar = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, StatusError),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = StatusError)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar", color = StatusError, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "No se encontró la misión con ID $itemId.",
                    color = TextSecondary
                )
            }

            OutlinedButton(
                onClick = onVolver,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Regresar al Listado")
            }
        }
    }
}