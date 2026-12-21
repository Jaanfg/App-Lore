package com.jaanfg.lore.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.screens.AvatarCircularLore
import com.jaanfg.lore.ui.theme.LocalLoreColors
import com.jaanfg.lore.ui.theme.LocalLorePreferencias
import com.jaanfg.lore.ui.theme.loreTexto

@Composable
fun MarcoAvatarPro(
    avatarModel: Any?,
    iniciales: String,
    tamano: Dp,
    marco: MarcoAvatarLore,
    colorBordeClasico: Color,
    fondoIniciales: Color,
    colorIniciales: Color,
    modifier: Modifier = Modifier,
    forzarAnimacionDesactivada: Boolean = false
) {
    val reducirAnimaciones = forzarAnimacionDesactivada || LocalLorePreferencias.current.reducirAnimaciones

    if (marco == MarcoAvatarLore.CLASICO) {
        AvatarCircularLore(
            avatarModel = avatarModel,
            iniciales = iniciales,
            tamano = tamano,
            colorBorde = colorBordeClasico,
            fondoIniciales = fondoIniciales,
            colorIniciales = colorIniciales,
            modifier = modifier
        )
        return
    }

    val colorPrimario = Color(marco.colorPrimarioHex)
    val colorSecundario = Color(marco.colorSecundarioHex)
    val colorBrillo = Color.White.copy(alpha = 0.92f)

    val anguloRotacion = if (reducirAnimaciones) {
        45f
    } else {
        val transicion = rememberInfiniteTransition(label = "marcoPro_${marco.clave}")
        val valor by transicion.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "anguloMarcoPro"
        )
        valor
    }

    val grosorAro = remember(tamano) {
        when {
            tamano >= 84.dp -> 4.5.dp
            tamano >= 56.dp -> 3.5.dp
            else -> 2.8.dp
        }
    }
    val paddingInterno = grosorAro + 2.dp
    val tamanoTotal = tamano + (paddingInterno * 2)

    val pincelDegradado = remember(colorPrimario, colorSecundario) {
        Brush.sweepGradient(
            colors = listOf(
                colorPrimario,
                colorBrillo,
                colorSecundario,
                colorPrimario.copy(alpha = 0.78f),
                colorPrimario
            )
        )
    }

    Box(
        modifier = modifier.size(tamanoTotal),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = grosorAro.toPx()
            val radioHalo = (size.minDimension / 2f) - (strokePx * 0.45f)

            drawCircle(
                color = colorPrimario.copy(alpha = 0.22f),
                radius = radioHalo,
                style = Stroke(width = strokePx * 1.9f)
            )

            rotate(degrees = anguloRotacion) {
                drawCircle(
                    brush = pincelDegradado,
                    radius = (size.minDimension - strokePx) / 2f,
                    style = Stroke(width = strokePx)
                )
            }
        }

        AvatarCircularLore(
            avatarModel = avatarModel,
            iniciales = iniciales,
            tamano = tamano,
            colorBorde = Color.Transparent,
            fondoIniciales = fondoIniciales,
            colorIniciales = colorIniciales
        )
    }
}

/**
 * Vista previa de Contagio Social: permite probar un marco Pro sobre tu propio avatar
 * antes de equiparlo (si eres Pro) o abrir el Paywall contextual de Cosméticos.
 */
@Composable
fun DialogoPreviaMarcoPro(
    marco: MarcoAvatarLore,
    miAvatarModel: Any?,
    misIniciales: String,
    esPro: Boolean,
    nombreAmigoPropietario: String? = null,
    onEquiparMarco: (MarcoAvatarLore) -> Unit,
    onAbrirPaywall: (ContextoPaywallPro) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    val colorMarco = Color(marco.colorPrimarioHex)

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colorMarco),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorMarco.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, colorMarco)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = colorMarco,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = loreTexto("MARCO ANIMADO · LORE PRO", "ANIMATED FRAME · LORE PRO"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(colores.primarioHero),
                    contentAlignment = Alignment.Center
                ) {
                    MarcoAvatarPro(
                        avatarModel = miAvatarModel,
                        iniciales = misIniciales,
                        tamano = 94.dp,
                        marco = marco,
                        colorBordeClasico = colores.acentoOro,
                        fondoIniciales = colores.acentoOro.copy(alpha = 0.24f),
                        colorIniciales = colores.sobrePrimarioHero
                    )
                }

                Text(
                    text = loreTexto(marco.tituloEs, marco.tituloEn),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (!nombreAmigoPropietario.isNullOrBlank()) {
                        loreTexto(
                            "Así luce el marco \"${marco.tituloEs}\" de $nombreAmigoPropietario sobre tu propio perfil en El Gremio y la Liga.",
                            "Here is how $nombreAmigoPropietario's \"${marco.tituloEn}\" frame looks on your own Guild and League profile."
                        )
                    } else {
                        loreTexto(
                            "Destaca tu avatar con un halo animado visible en tu Santuario, la Liga Semanal y El Gremio.",
                            "Make your avatar stand out with an animated halo visible across your Sanctuary, Weekly League, and Guild."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = {
                        if (esPro || !marco.soloPro) {
                            feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.7f)
                            onEquiparMarco(marco)
                            onCerrar()
                        } else {
                            feedback.vibrar(PatronHapticoLore.IMPACTO)
                            onCerrar()
                            onAbrirPaywall(ContextoPaywallPro.COSMETICOS_GREMIO)
                        }
                    },
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.acentoOro,
                        contentColor = colores.sobreAcentoOro
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = if (esPro || !marco.soloPro) Icons.Rounded.Check else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (esPro || !marco.soloPro) {
                            loreTexto("Equipar este marco", "Equip this frame")
                        } else {
                            loreTexto("Desbloquear con Lore Pro", "Unlock with Lore Pro")
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TextButton(onClick = onCerrar) {
                    Text(
                        text = loreTexto("Cerrar vista previa", "Close preview"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoSecundario
                    )
                }
            }
        }
    }
}