package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState
import com.javierrfg.lore.viewmodel.CategoriaLogro
import com.javierrfg.lore.viewmodel.LogroTrofeo
import com.javierrfg.lore.viewmodel.RangoTrofeo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecompensasScreen(
    uiState: AppUiState,
    onVolver: () -> Unit
) {
    var filtroActivo by remember { mutableStateOf("Todos") }
    val filtros = listOf("Todos", "Obtenidos", "Futuros", "Tablero", "Académico", "Bronce", "Plata", "Oro")

    val listaRecompensas = uiState.logros
    val totalObtenidas = listaRecompensas.count { it.obtenido }
    val totalBronce = listaRecompensas.count { it.rango == RangoTrofeo.BRONCE && it.obtenido }
    val metaBronce = listaRecompensas.count { it.rango == RangoTrofeo.BRONCE }
    val totalPlata = listaRecompensas.count { it.rango == RangoTrofeo.PLATA && it.obtenido }
    val metaPlata = listaRecompensas.count { it.rango == RangoTrofeo.PLATA }
    val totalOro = listaRecompensas.count { it.rango == RangoTrofeo.ORO && it.obtenido }
    val metaOro = listaRecompensas.count { it.rango == RangoTrofeo.ORO }

    val listaMostrada = when (filtroActivo) {
        "Obtenidos" -> listaRecompensas.filter { it.obtenido }
        "Futuros" -> listaRecompensas.filter { !it.obtenido }
        "Tablero" -> listaRecompensas.filter { it.categoria == CategoriaLogro.TABLERO }
        "Académico" -> listaRecompensas.filter { it.categoria == CategoriaLogro.ACADEMICO }
        "Bronce" -> listaRecompensas.filter { it.rango == RangoTrofeo.BRONCE }
        "Plata" -> listaRecompensas.filter { it.rango == RangoTrofeo.PLATA }
        "Oro" -> listaRecompensas.filter { it.rango == RangoTrofeo.ORO }
        else -> listaRecompensas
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
                        text = "Recompensas y Trofeos",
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = StudyPurplePrimary)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Vitrina de Trofeos",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$totalObtenidas / ${listaRecompensas.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudyAmberSoft,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val progresoTotal = if (listaRecompensas.isNotEmpty()) {
                        totalObtenidas.toFloat() / listaRecompensas.size.toFloat()
                    } else 0f

                    LinearProgressIndicator(
                        progress = { progresoTotal },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = StudyAmberAccent,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ResumenRangoTrofeo("Bronce", totalBronce, metaBronce, Color(0xFFF59E0B))
                        ResumenRangoTrofeo("Plata", totalPlata, metaPlata, Color(0xFFE2E8F0))
                        ResumenRangoTrofeo("Oro", totalOro, metaOro, Color(0xFFFDE047))
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtros) { filtro ->
                    FilterChip(
                        selected = filtroActivo == filtro,
                        onClick = { filtroActivo = filtro },
                        label = { Text(filtro) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudyPurplePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (listaMostrada.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aún no tienes trofeos en esta categoría.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(listaMostrada, key = { it.id }) { hito ->
                        TarjetaRecompensa(hito = hito)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumenRangoTrofeo(
    nombre: String,
    obtenidos: Int,
    total: Int,
    colorTinte: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = colorTinte,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "$nombre: $obtenidos/$total",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TarjetaRecompensa(hito: LogroTrofeo) {
    val colorTrofeo = when (hito.rango) {
        RangoTrofeo.BRONCE -> RankBronze
        RangoTrofeo.PLATA -> RankSilver
        RangoTrofeo.ORO -> RankGold
    }
    val esDeTablero = hito.categoria == CategoriaLogro.TABLERO

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (hito.obtenido) colorTrofeo.copy(alpha = 0.08f) else CardWhite
        ),
        border = BorderStroke(
            width = if (hito.obtenido) 1.5.dp else 1.dp,
            color = if (hito.obtenido) colorTrofeo.copy(alpha = 0.7f) else BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (hito.obtenido) colorTrofeo.copy(alpha = 0.16f)
                                else BorderSubtle.copy(alpha = 0.5f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hito.obtenido) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = "Trofeo de ${hito.rango.etiqueta}",
                            tint = if (hito.obtenido) colorTrofeo else TextSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column {
                        Text(
                            text = hito.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = hito.requisito,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorTrofeo.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = hito.rango.etiqueta.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorTrofeo,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (esDeTablero) StudyPurpleSoft else StudyAmberSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (esDeTablero) Icons.Default.Casino else Icons.Default.School,
                                contentDescription = null,
                                tint = if (esDeTablero) LorePurpuraReal else LoreOroMedieval,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = hito.categoria.etiqueta.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (esDeTablero) LorePurpuraReal else LoreTintaNoche,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = hito.premioDescripcion,
                style = MaterialTheme.typography.labelMedium,
                color = if (hito.obtenido) colorTrofeo else TextSecondary,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { hito.porcentaje },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = if (hito.obtenido) colorTrofeo else StudyPurplePrimary,
                    trackColor = BorderSubtle
                )

                val progresoMostrado = hito.progresoActual.coerceAtMost(hito.meta)
                if (hito.obtenido) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Completado",
                        tint = StatusSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "$progresoMostrado / ${hito.meta}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}