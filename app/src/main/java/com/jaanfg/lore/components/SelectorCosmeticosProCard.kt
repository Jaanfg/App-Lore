package com.jaanfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.model.TemaVisualLore
import com.jaanfg.lore.ui.theme.LocalLoreColors
import com.jaanfg.lore.ui.theme.LocalLorePlan
import com.jaanfg.lore.ui.theme.loreTexto

@Composable
fun SelectorCosmeticosProCard(
    temaActivo: TemaVisualLore,
    marcoActivo: MarcoAvatarLore,
    miAvatarModel: Any?,
    misIniciales: String,
    onSeleccionarTema: (TemaVisualLore) -> Unit,
    onSeleccionarMarco: (MarcoAvatarLore) -> Unit,
    onAbrirPaywall: (ContextoPaywallPro) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val esPro = LocalLorePlan.current.esPro
    val feedback = LocalLoreFeedback.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    var marcoEnPrevia by remember { mutableStateOf<MarcoAvatarLore?>(null) }

    marcoEnPrevia?.let { marco ->
        DialogoPreviaMarcoPro(
            marco = marco,
            miAvatarModel = miAvatarModel,
            misIniciales = misIniciales,
            esPro = esPro,
            onEquiparMarco = onSeleccionarMarco,
            onAbrirPaywall = onAbrirPaywall,
            onCerrar = { marcoEnPrevia = null }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = colores.primario,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = loreTexto("Temas y Marcos Pro", "Pro Themes & Frames"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal
                    )
                }

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (esPro) colores.acentoOroSuave else colores.acentoOro
                ) {
                    Text(
                        text = if (esPro) loreTexto("PRO ACTIVO", "PRO UNLOCKED") else "LORE PRO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (esPro) colores.primario else colores.sobreAcentoOro,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 1. Selector de Temas Visuales (Pergamino Real / Obsidiana Dorada / Bosque Élfico)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = loreTexto("Tema visual de la app", "App visual theme"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colores.textoPrincipal
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TemaVisualLore.entries.forEach { tema ->
                        val bloqueado = tema.soloPro && !esPro
                        val seleccionado = temaActivo == tema && !bloqueado
                        val colorFondo = Color(tema.colorMuestraFondoHex)
                        val colorAcento = Color(tema.colorMuestraAcentoHex)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (seleccionado) colores.primarioSuave else colores.superficieSutil)
                                .border(
                                    width = if (seleccionado) bordeDestacado else bordeSutil,
                                    color = if (seleccionado) colores.acentoOro else colores.borde,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    if (bloqueado) {
                                        onAbrirPaywall(ContextoPaywallPro.COSMETICOS_GREMIO)
                                    } else {
                                        onSeleccionarTema(tema)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(colorFondo, colorAcento)))
                                    .border(
                                        width = 1.8.dp,
                                        color = if (seleccionado) colores.acentoOro else colorAcento.copy(alpha = 0.7f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    seleccionado -> Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    bloqueado -> Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = loreTexto("Exclusivo Pro", "Pro only"),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = loreTexto(tema.tituloEs, tema.tituloEn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = colores.textoPrincipal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (tema.soloPro) {
                                Text(
                                    text = "PRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.acentoOro
                                )
                            } else {
                                Text(
                                    text = loreTexto("Base", "Base"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = bordeSutil, color = colores.borde)

            // 2. Selector de Marcos Animados de Avatar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = loreTexto("Marco de avatar", "Avatar frame"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.textoPrincipal
                    )
                    if (!esPro) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = loreTexto("Toca uno para probar", "Tap to preview"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.primario
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarcoAvatarLore.entries.forEach { marco ->
                        val bloqueado = marco.soloPro && !esPro
                        val seleccionado = marcoActivo == marco && !bloqueado

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (seleccionado) colores.primarioSuave else colores.superficieSutil)
                                .border(
                                    width = if (seleccionado) bordeDestacado else bordeSutil,
                                    color = if (seleccionado) colores.acentoOro else colores.borde,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    if (bloqueado) {
                                        marcoEnPrevia = marco
                                    } else {
                                        onSeleccionarMarco(marco)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MarcoAvatarPro(
                                    avatarModel = miAvatarModel,
                                    iniciales = misIniciales,
                                    tamano = 36.dp,
                                    marco = marco,
                                    colorBordeClasico = colores.acentoOro,
                                    fondoIniciales = colores.primarioHero,
                                    colorIniciales = colores.sobrePrimarioHero,
                                    forzarAnimacionDesactivada = !seleccionado
                                )
                                if (bloqueado) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = Color(marco.colorPrimarioHex),
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = loreTexto(marco.tituloEs, marco.tituloEn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (seleccionado) FontWeight.ExtraBold else FontWeight.Medium,
                                color = colores.textoPrincipal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}