package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState

private data class AtributoAcademico(
    val nombre: String,
    val nivel: Int,
    val progreso: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    uiState: AppUiState,
    correoUsuario: String,
    onAbrirCofre: () -> Unit,
    onComprarEscudo: () -> Unit,
    onComprarTitulo: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    val esPerfilJavier = correoUsuario.trim().startsWith("javier@lore", ignoreCase = true)
    val jefesDerrotados = uiState.misiones.count { it.jefeDerrotado }

    val mapaAtributos = linkedMapOf<String, Pair<String, Int>>()

    if (esPerfilJavier) {
        mapaAtributos["lógica y algoritmos"] = "Lógica y Algoritmos" to 5
        mapaAtributos["diseño de interfaces (ui)"] = "Diseño de Interfaces (UI)" to 4
        mapaAtributos["base de datos"] = "Base de Datos" to 4
    }

    uiState.misiones
        .filter { it.completada && it.asignatura.isNotBlank() }
        .groupBy { it.asignatura.trim().lowercase() }
        .forEach { (clave, misionesDeAsignatura) ->
            val nombreVisible = misionesDeAsignatura.first().asignatura.trim()
            val xpAsignatura = misionesDeAsignatura.sumOf {
                if (it.xpOtorgada > 0) it.xpOtorgada else it.recompensaXp
            }
            val nivelesGanados = (xpAsignatura / 300) + 1
            val existente = mapaAtributos[clave]
            if (existente != null) {
                mapaAtributos[clave] = existente.first to (existente.second + nivelesGanados)
            } else {
                mapaAtributos[clave] = nombreVisible to nivelesGanados
            }
        }

    val puntosConcentracion = uiState.rachaDias + uiState.cofresAbiertos + jefesDerrotados
    val nivelConcentracion = if (esPerfilJavier) 4 + puntosConcentracion else puntosConcentracion

    val listaAtributos = buildList {
        mapaAtributos.values.forEach { (nombre, nivel) ->
            add(
                AtributoAcademico(
                    nombre = nombre,
                    nivel = nivel,
                    progreso = (nivel / 10f).coerceIn(0.1f, 1f)
                )
            )
        }
        if (nivelConcentracion > 0) {
            add(
                AtributoAcademico(
                    nombre = "Concentración y Enfoque",
                    nivel = nivelConcentracion,
                    progreso = (nivelConcentracion / 10f).coerceIn(0.1f, 1f)
                )
            )
        }
    }

    Scaffold(
        containerColor = SurfaceBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite),
                navigationIcon = {
                    IconButton(onClick = {
                        onLimpiarMensaje()
                        onVolver()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Santuario del Héroe",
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = StudyPurplePrimary)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = uiState.tituloHeroe,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = correoUsuario.ifBlank { "Usuario autenticado" },
                        style = MaterialTheme.typography.bodySmall,
                        color = StudyAmberSoft
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Nivel ${uiState.nivelActual} • ${uiState.xpTotal} XP Acumulados",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Misiones completadas: ${uiState.totalCompletadas} de ${uiState.misiones.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "Racha automática: ${uiState.rachaDias} días consecutivos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TarjetaRecurso(
                    titulo = "Llaves",
                    valor = "${uiState.llaves}",
                    icono = Icons.Default.Key,
                    colorIcono = RankGold,
                    modifier = Modifier.weight(1f)
                )
                TarjetaRecurso(
                    titulo = "Monedas",
                    valor = "${uiState.monedas}",
                    icono = Icons.Default.MonetizationOn,
                    colorIcono = StudyAmberAccent,
                    modifier = Modifier.weight(1f)
                )
                TarjetaRecurso(
                    titulo = "Escudos",
                    valor = "${uiState.escudosRacha}",
                    icono = Icons.Default.Shield,
                    colorIcono = StudyPurplePrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (uiState.mensajeRecompensa != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusSuccessSoft),
                    border = BorderStroke(1.dp, StatusSuccess),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.mensajeRecompensa,
                        modifier = Modifier.padding(14.dp),
                        color = StatusSuccess,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint = StudyPurplePrimary
                        )
                        Text(
                            text = "Cofre del Gremio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "Derrota jefes en tus misiones para obtener llaves. Cada cofre entrega experiencia extra, monedas o nuevos títulos para tu perfil. Cofres abiertos: ${uiState.cofresAbiertos}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onAbrirCofre,
                        enabled = uiState.llaves > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudyAmberAccent,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (uiState.llaves > 0) "Abrir Cofre (Usa 1 Llave)" else "Sin llaves disponibles",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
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
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = StudyPurplePrimary
                        )
                        Text(
                            text = "Tienda del Gremio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    FilaTienda(
                        nombre = "Escudo de Racha",
                        detalle = "Respalda tu racha de días consecutivos",
                        costo = 350,
                        monedasUsuario = uiState.monedas,
                        onComprar = onComprarEscudo
                    )
                    HorizontalDivider(color = BorderSubtle)
                    FilaTienda(
                        nombre = "Título: Maestro del Gremio",
                        detalle = "Equipa rango de élite en tu perfil",
                        costo = 600,
                        monedasUsuario = uiState.monedas,
                        onComprar = onComprarTitulo
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Atributos Académicos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    if (listaAtributos.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "No tienes atributos académicos aún",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Completa misiones para desbloquear atributos personalizados según tus propias asignaturas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        listaAtributos.forEach { atributo ->
                            AtributoBarra(
                                nombre = atributo.nombre,
                                nivel = atributo.nivel,
                                progreso = atributo.progreso
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onCerrarSesion,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, StatusError),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = StatusError)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar Sesión", color = StatusError, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TarjetaRecurso(
    titulo: String,
    valor: String,
    icono: ImageVector,
    colorIcono: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icono, contentDescription = null, tint = colorIcono)
            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun FilaTienda(
    nombre: String,
    detalle: String,
    costo: Int,
    monedasUsuario: Int,
    onComprar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = nombre, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(text = detalle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onComprar,
            enabled = monedasUsuario >= costo,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StudyPurplePrimary),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = "Monedas",
                tint = StudyAmberAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("$costo", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AtributoBarra(
    nombre: String,
    nivel: Int,
    progreso: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = nombre, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                text = "NV. $nivel",
                style = MaterialTheme.typography.labelLarge,
                color = StudyPurplePrimary,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { progreso },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = StudyPurplePrimary,
            trackColor = StudyPurpleSoft
        )
    }
}