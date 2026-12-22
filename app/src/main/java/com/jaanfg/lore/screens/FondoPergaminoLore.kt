package com.jaanfg.lore.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jaanfg.lore.ui.theme.*
import java.io.File

@Composable
fun FondoPergaminoLore(
    marcoDoble: Boolean = false,
    mostrarMarco: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colores = LocalLoreColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colores.fondo)
            .drawWithCache {
                val mostrarAtmosfera = !colores.esAltoContraste
                val brilloSuperior = if (mostrarAtmosfera) {
                    Brush.radialGradient(
                        colors = if (colores.esModoNocturno) {
                            listOf(
                                colores.primarioHero.copy(alpha = if (marcoDoble) 0.24f else 0.14f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                colores.primarioSuave.copy(alpha = if (marcoDoble) 0.72f else 0.44f),
                                Color.Transparent
                            )
                        },
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.62f
                    )
                } else {
                    null
                }

                val brilloSecundario = if (mostrarAtmosfera && mostrarMarco) {
                    Brush.radialGradient(
                        colors = if (colores.esModoNocturno) {
                            listOf(
                                colores.acentoOro.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                colores.acentoOroSuave.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        },
                        center = Offset(size.width * 0.88f, size.height * 0.86f),
                        radius = size.maxDimension * 0.50f
                    )
                } else {
                    null
                }

                onDrawBehind {
                    brilloSuperior?.let { drawRect(brush = it) }
                    brilloSecundario?.let { drawRect(brush = it) }
                }
            }
    ) {
        content()
    }
}

@Composable
fun DivisorMedieval(modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current

    Row(
        modifier = modifier.fillMaxWidth(0.64f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.2.dp,
            color = colores.acentoOro.copy(alpha = 0.55f)
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(9.dp)
                .drawWithCache {
                    val rombo = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(size.width / 2f, size.height)
                        lineTo(0f, size.height / 2f)
                        close()
                    }
                    val colorRombo = colores.acentoOro
                    onDrawBehind {
                        drawPath(path = rombo, color = colorRombo)
                    }
                }
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.2.dp,
            color = colores.acentoOro.copy(alpha = 0.55f)
        )
    }
}

@Composable
fun EtiquetaPilar(
    texto: String,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colores.superficie,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde.copy(alpha = 0.8f))
    ) {
        Text(
            text = texto,
            color = colores.textoSecundario,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/**
 * Barra de progreso continua, animada y redondeada en estilo M3 Expressive.
 */
@Composable
fun BarraProgresoLore(
    progreso: Float,
    modifier: Modifier = Modifier,
    alto: Dp = 9.dp,
    colorIndicador: Color = LocalLoreColors.current.acentoOro,
    colorRiel: Color = LocalLoreColors.current.borde.copy(alpha = 0.45f),
    degradadoIndicador: Brush? = null
) {
    val reducir = LocalLorePreferencias.current.reducirAnimaciones
    val progresoAnimado by animateFloatAsState(
        targetValue = progreso.coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = if (reducir) 60 else 420,
            easing = FastOutSlowInEasing
        ),
        label = "progresoLore"
    )
    val forma = CircleShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .clip(forma)
            .background(colorRiel)
    ) {
        if (progresoAnimado > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progresoAnimado)
                    .clip(forma)
                    .then(
                        if (degradadoIndicador != null) {
                            Modifier.background(degradadoIndicador)
                        } else {
                            Modifier.background(colorIndicador)
                        }
                    )
            )
        }
    }
}

/**
 * Insignia circular de notificaciones no leídas con números tabulares y token centralizado.
 */
@Composable
fun InsigniaContadorLore(
    cantidad: Int,
    modifier: Modifier = Modifier
) {
    if (cantidad <= 0) return
    val colores = LocalLoreColors.current
    val texto = if (cantidad > 99) "99+" else cantidad.toString()

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(CircleShape)
            .background(colores.insigniaAlerta)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            color = colores.sobreInsigniaAlerta,
            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Aviso unificado M3 Expressive para estados de error o confirmación.
 */
@Composable
fun AvisoEstadoLore(
    mensaje: String,
    esError: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val colorPrincipal = if (esError) colores.error else colores.exito
    val colorFondo = if (esError) colores.errorSuave else colores.exitoSuave
    val icono = if (esError) LoreIcons.Advertencia else LoreIcons.Completado

    Surface(
        color = colorFondo,
        shape = RoundedCornerShape(LoreRadios.Campo),
        border = BorderStroke(
            width = if (colores.esAltoContraste) colores.bordeDestacadoDp.dp else 1.2.dp,
            color = colorPrincipal.copy(alpha = 0.65f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colorPrincipal,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = mensaje,
                color = colorPrincipal,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Avatar circular compartido entre Inicio, Registro, Perfil y visor de Amigos.
 */
@Composable
internal fun AvatarCircularLore(
    avatarModel: Any?,
    iniciales: String,
    tamano: Dp,
    colorBorde: Color,
    fondoIniciales: Color,
    colorIniciales: Color,
    modifier: Modifier = Modifier
) {
    val modeloNormalizado = remember(avatarModel) {
        when (avatarModel) {
            is String -> {
                val limpio = avatarModel.trim()
                when {
                    limpio.isBlank() -> null
                    limpio.startsWith("/") -> File(limpio).takeIf { it.exists() }
                    else -> limpio
                }
            }
            else -> avatarModel
        }
    }

    var falloCarga by remember(modeloNormalizado) { mutableStateOf(false) }
    val mostrarImagen = modeloNormalizado != null && !falloCarga

    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(fondoIniciales)
            .border(2.dp, colorBorde, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = iniciales.ifBlank { "L" },
            style = if (tamano >= 64.dp) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = colorIniciales,
            fontWeight = FontWeight.ExtraBold
        )

        if (mostrarImagen) {
            AsyncImage(
                model = modeloNormalizado,
                contentDescription = loreTexto("Foto de perfil", "Profile photo"),
                contentScale = ContentScale.Crop,
                onError = { falloCarga = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun loreTextFieldColors(): TextFieldColors {
    val colores = LocalLoreColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colores.primario,
        unfocusedBorderColor = colores.borde.copy(alpha = 0.85f),
        errorBorderColor = colores.error,
        disabledBorderColor = colores.borde.copy(alpha = 0.45f),
        focusedLabelColor = colores.primario,
        unfocusedLabelColor = colores.textoSecundario,
        errorLabelColor = colores.error,
        disabledLabelColor = colores.textoSecundario.copy(alpha = 0.55f),
        focusedTextColor = colores.textoPrincipal,
        unfocusedTextColor = colores.textoPrincipal,
        errorTextColor = colores.textoPrincipal,
        disabledTextColor = colores.textoSecundario.copy(alpha = 0.65f),
        focusedPlaceholderColor = colores.textoSecundario.copy(alpha = 0.7f),
        unfocusedPlaceholderColor = colores.textoSecundario.copy(alpha = 0.7f),
        errorPlaceholderColor = colores.textoSecundario.copy(alpha = 0.7f),
        focusedLeadingIconColor = colores.primario,
        unfocusedLeadingIconColor = colores.textoSecundario,
        errorLeadingIconColor = colores.error,
        focusedTrailingIconColor = colores.primario,
        unfocusedTrailingIconColor = colores.textoSecundario,
        errorTrailingIconColor = colores.error,
        focusedSupportingTextColor = colores.textoSecundario,
        unfocusedSupportingTextColor = colores.textoSecundario,
        errorSupportingTextColor = colores.error,
        focusedContainerColor = colores.superficieElevada,
        unfocusedContainerColor = colores.superficie,
        errorContainerColor = colores.superficie,
        disabledContainerColor = colores.superficieSutil,
        cursorColor = colores.primario,
        errorCursorColor = colores.error
    )
}