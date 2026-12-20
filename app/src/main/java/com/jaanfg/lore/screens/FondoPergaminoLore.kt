package com.jaanfg.lore.screens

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val dibujarMarco = mostrarMarco && !colores.esAltoContraste

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colores.fondo)
            .drawWithCache {
                val mostrarDegradado = !colores.esAltoContraste
                val pincelAtmosfera = if (mostrarDegradado) {
                    Brush.verticalGradient(
                        colors = if (colores.esModoNocturno) {
                            listOf(
                                colores.fondo,
                                colores.superficie.copy(alpha = 0.42f),
                                colores.fondo
                            )
                        } else {
                            listOf(
                                colores.fondo,
                                colores.acentoOroSuave.copy(alpha = 0.24f),
                                colores.fondo
                            )
                        }
                    )
                } else {
                    null
                }
                onDrawBehind {
                    pincelAtmosfera?.let { drawRect(brush = it) }
                }
            }
    ) {
        if (dibujarMarco) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .drawWithCache {
                        val margenExterno = if (marcoDoble) 10.dp.toPx() else 6.dp.toPx()
                        val margenInterno = 15.dp.toPx()
                        val radioExterno = CornerRadius(if (marcoDoble) 18.dp.toPx() else 14.dp.toPx())
                        val radioInterno = CornerRadius(14.dp.toPx())
                        val trazoExterno = Stroke(
                            width = if (marcoDoble) colores.bordeDestacadoDp.dp.toPx() else colores.bordeSutilDp.dp.toPx()
                        )
                        val trazoInterno = Stroke(width = 1.dp.toPx())
                        val colorExterno = colores.borde.copy(
                            alpha = when {
                                marcoDoble -> 0.85f
                                colores.esModoNocturno -> 0.45f
                                else -> 0.65f
                            }
                        )
                        val colorInterno = colores.acentoOro.copy(alpha = 0.38f)

                        onDrawBehind {
                            val anchoExt = (size.width - margenExterno * 2).coerceAtLeast(0f)
                            val altoExt = (size.height - margenExterno * 2).coerceAtLeast(0f)
                            if (anchoExt > 0f && altoExt > 0f) {
                                drawRoundRect(
                                    color = colorExterno,
                                    topLeft = Offset(margenExterno, margenExterno),
                                    size = Size(anchoExt, altoExt),
                                    cornerRadius = radioExterno,
                                    style = trazoExterno
                                )
                            }
                            if (marcoDoble) {
                                val anchoInt = (size.width - margenInterno * 2).coerceAtLeast(0f)
                                val altoInt = (size.height - margenInterno * 2).coerceAtLeast(0f)
                                if (anchoInt > 0f && altoInt > 0f) {
                                    drawRoundRect(
                                        color = colorInterno,
                                        topLeft = Offset(margenInterno, margenInterno),
                                        size = Size(anchoInt, altoInt),
                                        cornerRadius = radioInterno,
                                        style = trazoInterno
                                    )
                                }
                            }
                        }
                    }
            )
        }

        content()
    }
}

@Composable
fun DivisorMedieval(modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current

    Row(
        modifier = modifier.fillMaxWidth(0.68f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.2.dp,
            color = colores.acentoOro.copy(alpha = 0.65f)
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(10.dp)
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
            color = colores.acentoOro.copy(alpha = 0.65f)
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
        shape = RoundedCornerShape(8.dp),
        color = colores.superficie,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Text(
            text = texto,
            color = colores.textoSecundario,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * Barra de progreso continua y redondeada sin el indicador de punto final de Material 3.
 */
@Composable
fun BarraProgresoLore(
    progreso: Float,
    modifier: Modifier = Modifier,
    alto: Dp = 8.dp,
    colorIndicador: Color = LocalLoreColors.current.acentoOro,
    colorRiel: Color = LocalLoreColors.current.borde.copy(alpha = 0.65f)
) {
    val progresoSeguro = progreso.coerceIn(0f, 1f)
    val forma = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .clip(forma)
            .background(colorRiel)
    ) {
        if (progresoSeguro > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progresoSeguro)
                    .clip(forma)
                    .background(colorIndicador)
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
 * Aviso unificado para estados de error o confirmación en formularios y pantallas de acceso.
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
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colorPrincipal),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colorPrincipal,
                modifier = Modifier.size(18.dp)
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
 * Muestra las iniciales automáticamente si no hay imagen o si falla la carga.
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
        unfocusedBorderColor = colores.borde,
        errorBorderColor = colores.error,
        disabledBorderColor = colores.borde.copy(alpha = 0.5f),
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
        focusedContainerColor = colores.superficie,
        unfocusedContainerColor = colores.superficie,
        errorContainerColor = colores.superficie,
        disabledContainerColor = colores.superficieSutil,
        cursorColor = colores.primario,
        errorCursorColor = colores.error
    )
}