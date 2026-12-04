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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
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
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState
import com.javierrfg.lore.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    uiState: AppUiState,
    correoUsuario: String,
    onIrAListado: () -> Unit,
    onIrAFormulario: () -> Unit,
    onIrACalendario: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrARecompensas: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    Scaffold(
        containerColor = SurfaceBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CardWhite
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
                colors = CardDefaults.cardColors(containerColor = StudyPurplePrimary)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Bienvenido Aventurero",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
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
                        text = "Transforma tus entregas académicas en misiones de aventura, supera la procrastinación y sube de nivel tu semestre.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            // Tarjeta de Nivel y Barra de Experiencia desde Room
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Nivel Actual",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "Nivel ${uiState.nivelActual} - ${uiState.tituloHeroe}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudyPurpleSoft
                        ) {
                            Text(
                                text = "${uiState.xpTotal} XP Total",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = StudyPurplePrimary,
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
                        color = StudyAmberAccent,
                        trackColor = BorderSubtle
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${uiState.xpEnNivelActual} / ${uiState.xpParaSiguienteNivel} XP para el siguiente nivel",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Resumen de estadisticas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${uiState.totalPendientes}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StudyPurplePrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Pendientes",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${uiState.totalCompletadas}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StatusSuccess,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Completadas",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Accesos principales
            Button(
                onClick = onIrAListado,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudyPurplePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tablero de Misiones Activas", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onIrAFormulario,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudyAmberAccent,
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Crear Nueva Misión", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onIrACalendario,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, StudyPurplePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = StudyPurplePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calendario de Misiones",
                    color = StudyPurplePrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onIrAPerfil,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, StudyPurplePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = StudyPurplePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Santuario del Héroe",
                    color = StudyPurplePrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onIrARecompensas,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, StudyAmberAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RankGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Recompensas y Logros",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}