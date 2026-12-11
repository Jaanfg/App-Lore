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

private enum class FiltroRecompensa(val es: String, val en: String) {
    TODOS("Todos", "All"),
    OBTENIDOS("Obtenidos", "Unlocked"),
    FUTUROS("Futuros", "Locked"),
    TABLERO("Tablero", "Board"),
    ACADEMICO("Académico", "Academic"),
    BRONCE("Bronce", "Bronze"),
    PLATA("Plata", "Silver"),
    ORO("Oro", "Gold")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecompensasScreen(
    uiState: AppUiState,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esNocturno = LocalLorePreferencias.current.modoNocturno

    var filtroActivo by remember { mutableStateOf(FiltroRecompensa.TODOS) }

    val listaRecompensas = uiState.logros
    val totalObtenidas = listaRecompensas.count { it.obtenido }
    val totalBronce = listaRecompensas.count { it.rango == RangoTrofeo.BRONCE && it.obtenido }
    val metaBronce = listaRecompensas.count { it.rango == RangoTrofeo.BRONCE }
    val totalPlata = listaRecompensas.count { it.rango == RangoTrofeo.PLATA && it.obtenido }
    val metaPlata = listaRecompensas.count { it.rango == RangoTrofeo.PLATA }
    val totalOro = listaRecompensas.count { it.rango == RangoTrofeo.ORO && it.obtenido }
    val metaOro = listaRecompensas.count { it.rango == RangoTrofeo.ORO }

    val listaMostrada = when (filtroActivo) {
        FiltroRecompensa.OBTENIDOS -> listaRecompensas.filter { it.obtenido }
        FiltroRecompensa.FUTUROS -> listaRecompensas.filter { !it.obtenido }
        FiltroRecompensa.TABLERO -> listaRecompensas.filter { it.categoria == CategoriaLogro.TABLERO }
        FiltroRecompensa.ACADEMICO -> listaRecompensas.filter { it.categoria == CategoriaLogro.ACADEMICO }
        FiltroRecompensa.BRONCE -> listaRecompensas.filter { it.rango == RangoTrofeo.BRONCE }
        FiltroRecompensa.PLATA -> listaRecompensas.filter { it.rango == RangoTrofeo.PLATA }
        FiltroRecompensa.ORO -> listaRecompensas.filter { it.rango == RangoTrofeo.ORO }
        FiltroRecompensa.TODOS -> listaRecompensas
    }

    Scaffold(
        containerColor = colores.fondo,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colores.superficie,
                        titleContentColor = colores.textoPrincipal
                    ),
                    navigationIcon = {
                        IconButton(onClick = onVolver) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = loreTexto("Volver", "Back"),
                                tint = colores.primario
                            )
                        }
                    },
                    title = {
                        Text(
                            text = loreTexto("Recompensas y Trofeos", "Rewards & Trophies"),
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
                    }
                )
                HorizontalDivider(thickness = grosorBorde, color = colores.borde)
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta resumen de trofeos
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colores.primario),
                border = BorderStroke(2.dp, colores.acentoOro)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = loreTexto("Vitrina de Trofeos", "Trophy Showcase"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.sobrePrimario,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$totalObtenidas / ${listaRecompensas.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.acentoOro,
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
                        color = colores.acentoOro,
                        trackColor = colores.sobrePrimario.copy(alpha = 0.25f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ResumenRangoTrofeo(
                            nombre = loreTexto("Bronce", "Bronze"),
                            obtenidos = totalBronce,
                            total = metaBronce,
                            colorTinte = Color(0xFFF59E0B),
                            colorTexto = colores.sobrePrimario
                        )
                        ResumenRangoTrofeo(
                            nombre = loreTexto("Plata", "Silver"),
                            obtenidos = totalPlata,
                            total = metaPlata,
                            colorTinte = Color(0xFFE2E8F0),
                            colorTexto = colores.sobrePrimario
                        )
                        ResumenRangoTrofeo(
                            nombre = loreTexto("Oro", "Gold"),
                            obtenidos = totalOro,
                            total = metaOro,
                            colorTinte = Color(0xFFFDE047),
                            colorTexto = colores.sobrePrimario
                        )
                    }
                }
            }

            // Filtros por estado, origen y rango
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FiltroRecompensa.entries) { filtro ->
                    val seleccionado = filtroActivo == filtro
                    FilterChip(
                        selected = seleccionado,
                        onClick = { filtroActivo = filtro },
                        label = {
                            Text(
                                text = loreTexto(filtro.es, filtro.en),
                                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colores.superficie,
                            labelColor = colores.textoPrincipal,
                            selectedContainerColor = colores.primario,
                            selectedLabelColor = colores.sobrePrimario
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = seleccionado,
                            borderColor = colores.borde,
                            selectedBorderColor = colores.acentoOro,
                            borderWidth = grosorBorde,
                            selectedBorderWidth = grosorBorde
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
                        text = loreTexto(
                            "Aún no tienes trofeos en esta categoría.",
                            "You don't have trophies in this category yet."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoSecundario
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(listaMostrada, key = { it.id }) { hito ->
                        TarjetaRecompensa(hito = hito, esNocturno = esNocturno)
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
    colorTinte: Color,
    colorTexto: Color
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
            color = colorTexto,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TarjetaRecompensa(
    hito: LogroTrofeo,
    esNocturno: Boolean
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    val colorTrofeo = when (hito.rango) {
        RangoTrofeo.BRONCE -> if (esNocturno) Color(0xFFE09F5A) else RankBronze
        RangoTrofeo.PLATA -> if (esNocturno) Color(0xFFCBD5E1) else RankSilver
        RangoTrofeo.ORO -> colores.acentoOro
    }
    val esDeTablero = hito.categoria == CategoriaLogro.TABLERO

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = if (hito.obtenido) (grosorBorde + 0.5.dp) else grosorBorde,
            color = if (hito.obtenido) colorTrofeo else colores.borde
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
                                if (hito.obtenido) colorTrofeo.copy(alpha = 0.18f)
                                else colores.borde.copy(alpha = 0.35f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hito.obtenido) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = loreTexto(
                                "Trofeo de ${hito.rango.etiqueta}",
                                "${hito.rango.etiqueta} trophy"
                            ),
                            tint = if (hito.obtenido) colorTrofeo else colores.textoSecundario,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column {
                        Text(
                            text = hito.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = hito.requisito,
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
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
                        color = colorTrofeo.copy(alpha = 0.16f)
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
                        color = if (esDeTablero) colores.primarioSuave else colores.acentoOroSuave
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (esDeTablero) Icons.Default.Casino else Icons.Default.School,
                                contentDescription = null,
                                tint = if (esDeTablero) colores.primario else colores.acentoOro,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (esDeTablero) {
                                    loreTexto("TABLERO", "BOARD")
                                } else {
                                    loreTexto("ACADÉMICO", "ACADEMIC")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (esDeTablero) colores.primario else colores.textoPrincipal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = hito.premioDescripcion,
                style = MaterialTheme.typography.labelMedium,
                color = if (hito.obtenido) colorTrofeo else colores.textoSecundario,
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
                    color = if (hito.obtenido) colorTrofeo else colores.primario,
                    trackColor = colores.borde
                )

                val progresoMostrado = hito.progresoActual.coerceAtMost(hito.meta)
                if (hito.obtenido) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = loreTexto("Completado", "Completed"),
                        tint = colores.exito,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "$progresoMostrado / ${hito.meta}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoSecundario,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}