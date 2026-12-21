package com.jaanfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.ui.theme.LocalLoreColors
import com.jaanfg.lore.ui.theme.LocalLorePlan
import com.jaanfg.lore.ui.theme.LoreIcons
import com.jaanfg.lore.ui.theme.conNumerosTabulares
import com.jaanfg.lore.ui.theme.loreTexto
import com.jaanfg.lore.util.AnaliticaLoreHelper

@Composable
fun PanelAnaliticaProCard(
    misiones: List<Item>,
    cronicas: List<CronicaGrimorio>,
    onAbrirPaywall: (ContextoPaywallPro) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val esPro = LocalLorePlan.current.esPro
    val feedback = LocalLoreFeedback.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    val resumen = remember(misiones, cronicas) {
        AnaliticaLoreHelper.calcular(misiones, cronicas)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = if (esPro) bordeSutil else bordeDestacado,
            color = if (esPro) colores.borde else colores.acentoOro.copy(alpha = 0.75f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = LoreIcons.Trofeo,
                        contentDescription = null,
                        tint = if (esPro) colores.primario else colores.acentoOro,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = loreTexto("Analítica Histórica", "Historical Analytics"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (esPro) colores.acentoOroSuave else colores.acentoOro
                ) {
                    Text(
                        text = if (esPro) "LORE PRO" else "PRO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (esPro) colores.primario else colores.sobreAcentoOro,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 3 KPI rápidos (visibles como resumen; el desglose completo es Pro)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CajaKpiAnalitica(
                    valor = "${resumen.tasaCumplimientoPct}%",
                    etiqueta = loreTexto("Cumplimiento", "Completion"),
                    colorValor = colores.exito,
                    modifier = Modifier.weight(1f)
                )
                CajaKpiAnalitica(
                    valor = "${resumen.jefesDerrotados}",
                    etiqueta = loreTexto("Jefes", "Bosses"),
                    colorValor = colores.primario,
                    modifier = Modifier.weight(1f)
                )
                CajaKpiAnalitica(
                    valor = if (esPro) "${resumen.xpPromedioPorMision}" else "•••",
                    etiqueta = loreTexto("XP / misión", "XP / quest"),
                    colorValor = colores.acentoOro,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!esPro) {
                // Vista previa bloqueada para Plan Gratis
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loreTexto(
                                    "Desbloquea el desglose por asignatura y tus Santuarios más productivos.",
                                    "Unlock per-subject breakdown and your most productive Sanctuaries."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                onAbrirPaywall(ContextoPaywallPro.GENERAL)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.acentoOro,
                                contentColor = colores.sobreAcentoOro
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = loreTexto("Ver Analítica con Lore Pro", "Unlock Analytics with Lore Pro"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                // Desglose completo exclusivo Lore Pro
                HorizontalDivider(thickness = bordeSutil, color = colores.borde)

                // Sección 1: Rendimiento por asignatura
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(LoreIcons.Asignatura, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                    Text(
                        text = loreTexto("Rendimiento por asignatura", "Performance by subject"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.textoPrincipal
                    )
                }

                if (resumen.porAsignatura.isEmpty()) {
                    Text(
                        text = loreTexto(
                            "Aún no tienes misiones con asignatura registrada para analizar.",
                            "No subject-tagged quests recorded yet."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        resumen.porAsignatura.take(5).forEach { ramo ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ramo.nombre,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colores.textoPrincipal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${ramo.completadas}/${ramo.totales} · ${ramo.xpAcumulada} XP",
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.primario,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                BarraAnaliticaSimple(
                                    progreso = ramo.progreso,
                                    colorBarra = colores.primario,
                                    colorFondo = colores.primarioSuave
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = bordeSutil, color = colores.borde)

                // Sección 2: Santuarios GPS más productivos
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(LoreIcons.Ubicacion, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                    Text(
                        text = loreTexto("Santuarios más productivos", "Most productive Sanctuaries"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.textoPrincipal
                    )
                }

                if (resumen.porSantuario.isEmpty()) {
                    Text(
                        text = loreTexto(
                            "Guarda la ubicación de tus lugares de estudio en el Grimorio para ver dónde rindes mejor.",
                            "Save study spots in your Grimoire to see where you focus best."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    val maxCronicas = resumen.porSantuario.maxOf { it.totalCronicas }.coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        resumen.porSantuario.take(4).forEachIndexed { idx, lugar ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = colores.superficieSutil,
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (idx == 0) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = colores.acentoOro,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = lugar.nombre,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colores.textoPrincipal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = loreTexto(
                                                "${lugar.totalCronicas} crón. · ${lugar.documentosAdjuntos} docs",
                                                "${lugar.totalCronicas} notes · ${lugar.documentosAdjuntos} docs"
                                            ),
                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                            color = colores.textoSecundario
                                        )
                                    }
                                    BarraAnaliticaSimple(
                                        progreso = (lugar.totalCronicas.toFloat() / maxCronicas.toFloat()).coerceIn(0.15f, 1f),
                                        colorBarra = colores.acentoOro,
                                        colorFondo = colores.acentoOroSuave
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CajaKpiAnalitica(
    valor: String,
    etiqueta: String,
    colorValor: Color,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = colores.superficieSutil,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = valor,
                style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                fontWeight = FontWeight.ExtraBold,
                color = colorValor,
                maxLines = 1
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = colores.textoSecundario,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BarraAnaliticaSimple(
    progreso: Float,
    colorBarra: Color,
    colorFondo: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colorFondo)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progreso.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(colorBarra)
        )
    }
}