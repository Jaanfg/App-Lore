package com.jaanfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.PaletaLoreWrapped
import com.jaanfg.lore.ui.theme.LocalLoreColors
import com.jaanfg.lore.ui.theme.LocalLorePlan
import com.jaanfg.lore.ui.theme.loreTexto

@Composable
fun SelectorPaletaWrappedCard(
    paletaSeleccionada: PaletaLoreWrapped,
    onSeleccionarPaleta: (PaletaLoreWrapped) -> Unit,
    onAbrirPaywallWrapped: (ContextoPaywallPro) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val esPro = LocalLorePlan.current.esPro
    val feedback = LocalLoreFeedback.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = colores.primario,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = loreTexto("Paleta de exportación 9:16", "9:16 Export Palette"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal
                    )
                }

                if (esPro) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Text(
                            text = loreTexto("SIN MARCA", "CLEAN PRO"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.primario,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaletaLoreWrapped.entries.forEach { paleta ->
                    val bloqueada = paleta.soloPro && !esPro
                    val activa = paletaSeleccionada == paleta && !bloqueada
                    val colorFondoSup = Color(paleta.fondoSuperiorHex)
                    val colorFondoInf = Color(paleta.fondoInferiorHex)
                    val colorAcento = Color(paleta.acentoHex)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (activa) colores.primarioSuave else colores.superficieSutil)
                            .border(
                                width = if (activa) bordeDestacado else bordeSutil,
                                color = when {
                                    activa -> colores.acentoOro
                                    bloqueada -> colores.borde
                                    else -> colores.borde
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                if (bloqueada) {
                                    onAbrirPaywallWrapped(ContextoPaywallPro.LORE_WRAPPED)
                                } else {
                                    onSeleccionarPaleta(paleta)
                                }
                            }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Mini vista previa 9:16 de la tarjeta
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Brush.verticalGradient(listOf(colorFondoSup, colorFondoInf)))
                                .border(1.5.dp, colorAcento, RoundedCornerShape(9.dp))
                                .padding(6.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colorAcento)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(paleta.tarjetaHex))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(paleta.textoSecundarioHex).copy(alpha = 0.7f))
                                )
                            }

                            if (activa) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(colorAcento),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            } else if (bloqueada) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = loreTexto("Exclusivo Lore Pro", "Lore Pro only"),
                                        tint = colorAcento,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = loreTexto(paleta.tituloEs, paleta.tituloEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (activa) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = colores.textoPrincipal,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (paleta.soloPro) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = if (esPro) colores.acentoOroSuave else colores.acentoOro
                            ) {
                                Text(
                                    text = "PRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (esPro) colores.primario else colores.sobreAcentoOro,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Aviso de marca de agua (tocar abre PaywallProSheet si es Gratis)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !esPro) {
                        onAbrirPaywallWrapped(ContextoPaywallPro.LORE_WRAPPED)
                    },
                shape = RoundedCornerShape(10.dp),
                color = if (esPro) colores.exitoSuave else colores.acentoOroSuave,
                border = BorderStroke(1.dp, if (esPro) colores.exito else colores.acentoOro)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = if (esPro) colores.exito else colores.acentoOro,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (esPro) {
                            loreTexto(
                                "Lore Pro activo: tu imagen 9:16 se exporta sin marca de agua.",
                                "Lore Pro active: your 9:16 image exports with no watermark."
                            )
                        } else {
                            loreTexto(
                                "Plan Gratis incluye marca de agua. Toca aquí para quitarla y desbloquear las 2 paletas Pro.",
                                "Free plan includes a watermark. Tap here to remove it and unlock both Pro palettes."
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoPrincipal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}