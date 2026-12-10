package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.R
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    uiState: AppUiState,
    correoUsuario: String,
    totalCronicasNube: Int,
    dadosDisponiblesTablero: Int,
    onIrATablero: () -> Unit,
    onIrAGrimorio: () -> Unit,
    onIrAListado: () -> Unit,
    onIrAFormulario: () -> Unit,
    onIrACalendario: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrARecompensas: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = LoreMarfil
                        ),
                        title = {
                            Image(
                                painter = painterResource(id = R.drawable.logo_lore),
                                contentDescription = "Lore",
                                modifier = Modifier.height(34.dp),
                                contentScale = ContentScale.Fit
                            )
                        },
                        actions = {
                            IconButton(onClick = onCerrarSesion) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Cerrar sesión",
                                    tint = StatusError
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = 1.5.dp, color = LoreBordePiedra)
                }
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
                // Tarjeta de bienvenida
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LorePurpuraReal),
                    border = BorderStroke(1.5.dp, LoreOroMedieval),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Bienvenido, Aventurero",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (correoUsuario.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sesión activa: $correoUsuario",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudyAmberSoft
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Organiza tus entregas, registra tus crónicas de estudio en la nube y avanza por el tablero medieval.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                // Tarjeta de Nivel y Barra de Experiencia
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LoreMarfil),
                    border = BorderStroke(1.5.dp, LoreBordePiedra),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nivel Actual",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LoreAceroPizarra
                                )
                                Text(
                                    text = "Nivel ${uiState.nivelActual} - ${uiState.tituloHeroe}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoreTintaNoche
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StudyAmberSoft,
                                border = BorderStroke(1.dp, LoreOroMedieval)
                            ) {
                                Text(
                                    text = "${uiState.xpTotal} XP",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LoreTintaNoche,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { uiState.progresoNivel },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = LoreOroMedieval,
                            trackColor = LoreBordePiedra
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "${uiState.xpEnNivelActual} / ${uiState.xpParaSiguienteNivel} XP para el siguiente nivel",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoreAceroPizarra
                        )
                    }
                }

                // Resumen rapido
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TarjetaMetricaInicio(
                        valor = "${uiState.totalPendientes}",
                        etiqueta = "Pendientes",
                        colorValor = LorePurpuraReal,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaMetricaInicio(
                        valor = "${uiState.totalCompletadas}",
                        etiqueta = "Completadas",
                        colorValor = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaMetricaInicio(
                        valor = "$totalCronicasNube",
                        etiqueta = "Crónicas",
                        colorValor = LoreOroMedieval,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tablero Medieval
                Button(
                    onClick = onIrATablero,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LorePurpuraReal,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, LoreOroMedieval),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tablero Medieval ($dadosDisponiblesTablero dados)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Grimorio de Estudio
                Button(
                    onClick = onIrAGrimorio,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LoreOroMedieval,
                        contentColor = LoreTintaNoche
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Grimorio de Estudio (Nube y GPS)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Accesos principales
                Button(
                    onClick = onIrAListado,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LoreMarfil,
                        contentColor = LorePurpuraReal
                    ),
                    border = BorderStroke(1.5.dp, LorePurpuraReal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tablero de Misiones Activas", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onIrAFormulario,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LoreMarfil,
                        contentColor = LoreTintaNoche
                    ),
                    border = BorderStroke(1.5.dp, LoreOroMedieval),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, tint = LoreOroMedieval)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Crear Nueva Misión", fontWeight = FontWeight.Bold, color = LoreTintaNoche)
                }

                OutlinedButton(
                    onClick = onIrACalendario,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LoreMarfil,
                        contentColor = LorePurpuraReal
                    ),
                    border = BorderStroke(1.5.dp, LoreBordePiedra),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = LorePurpuraReal)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Calendario de Misiones",
                        color = LoreTintaNoche,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onIrAPerfil,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LoreMarfil,
                        contentColor = LorePurpuraReal
                    ),
                    border = BorderStroke(1.5.dp, LoreBordePiedra),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = LorePurpuraReal)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Santuario del Héroe",
                        color = LoreTintaNoche,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onIrARecompensas,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LoreMarfil,
                        contentColor = LoreTintaNoche
                    ),
                    border = BorderStroke(1.5.dp, LoreOroMedieval),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = LoreOroMedieval)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Recompensas y Logros",
                        color = LoreTintaNoche,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaMetricaInicio(
    valor: String,
    etiqueta: String,
    colorValor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LoreMarfil),
        border = BorderStroke(1.5.dp, LoreBordePiedra)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineSmall,
                color = colorValor,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = LoreAceroPizarra,
                fontWeight = FontWeight.Medium
            )
        }
    }
}