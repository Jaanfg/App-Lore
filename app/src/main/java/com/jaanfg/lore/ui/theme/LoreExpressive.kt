package com.jaanfg.lore.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Jerarquía de radios Material Design 3 Expressive para Lore.
 */
object LoreRadios {
    val Hero: Dp = 28.dp
    val Tarjeta: Dp = 20.dp
    val Campo: Dp = 16.dp
    val Chip: Dp = 12.dp
    val Pildora: Dp = 999.dp
}

val LoreShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(LoreRadios.Chip),
    medium = RoundedCornerShape(LoreRadios.Tarjeta),
    large = RoundedCornerShape(LoreRadios.Hero),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Micro-rebote con física de resorte (M3 Expressive) respetando "Reducir animaciones".
 */
fun Modifier.loreSpringPress(
    interactionSource: MutableInteractionSource,
    escalaPresionado: Float = 0.96f
): Modifier = composed {
    val reducir = LocalLorePreferencias.current.reducirAnimaciones
    val presionado by interactionSource.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado && !reducir) escalaPresionado else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "loreSpringScale"
    )
    this.scale(escala)
}

/**
 * Botón CTA principal en píldora completa con degradado expresivo, sombra tonal y física Spring.
 */
@Composable
fun LoreExpressivePrimaryButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false,
    icono: ImageVector? = null,
    colorInicio: Color = LocalLoreColors.current.primarioHero,
    colorFin: Color = LocalLoreColors.current.primarioHeroFin,
    colorContenido: Color = LocalLoreColors.current.sobrePrimarioHero,
    colorBordeDestacado: Color? = LocalLoreColors.current.acentoOro.copy(alpha = 0.72f),
    altura: Dp = 54.dp
) {
    val colores = LocalLoreColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val forma = CircleShape
    val fondoBrush = if (enabled) {
        Brush.horizontalGradient(listOf(colorInicio, colorFin))
    } else {
        Brush.horizontalGradient(
            listOf(
                colores.superficieSutil,
                colores.superficieSutil
            )
        )
    }

    Box(
        modifier = modifier
            .loreSpringPress(interactionSource)
            .heightIn(min = altura)
            .then(
                if (enabled && !colores.esAltoContraste) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = forma,
                        ambientColor = colorInicio.copy(alpha = 0.40f),
                        spotColor = colorInicio.copy(alpha = 0.45f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(forma)
            .background(fondoBrush)
            .clickable(
                enabled = enabled && !cargando,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = colorContenido),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.Transparent,
            shape = forma,
            border = if (enabled && colorBordeDestacado != null) {
                BorderStroke(
                    width = if (colores.esAltoContraste) colores.bordeDestacadoDp.dp else 1.2.dp,
                    color = colorBordeDestacado
                )
            } else {
                null
            },
            modifier = Modifier.matchParentSize()
        ) {}

        Row(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (cargando) {
                CircularProgressIndicator(
                    color = colores.acentoOro,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                if (icono != null) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = if (enabled) colorContenido else colores.textoSecundario,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = texto,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (enabled) colorContenido else colores.textoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Botón secundario tonal en píldora completa con física Spring y soporte para ícono personalizado.
 */
@Composable
fun LoreExpressiveTonalButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colorFondo: Color = LocalLoreColors.current.superficieElevada,
    colorContenido: Color = LocalLoreColors.current.textoPrincipal,
    colorBorde: Color = LocalLoreColors.current.borde,
    altura: Dp = 52.dp,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val colores = LocalLoreColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = if (enabled) colorFondo else colores.superficieSutil,
        contentColor = if (enabled) colorContenido else colores.textoSecundario,
        border = BorderStroke(colores.bordeSutilDp.dp, colorBorde),
        shadowElevation = if (enabled && !colores.esModoNocturno) 2.dp else 0.dp,
        modifier = modifier
            .loreSpringPress(interactionSource)
            .heightIn(min = altura)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Connected Button Group (Material 3 Expressive):
 * Las opciones comparten una barra conectada y la opción seleccionada adopta radio píldora completo.
 */
@Composable
fun <T> LoreConnectedButtonGroup(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    onSeleccionar: (T) -> Unit,
    modifier: Modifier = Modifier,
    colorActivoFondo: Color = LocalLoreColors.current.primario,
    colorActivoTexto: Color = LocalLoreColors.current.sobrePrimario,
    colorInactivoFondo: Color = LocalLoreColors.current.superficieSutil,
    colorInactivoTexto: Color = LocalLoreColors.current.textoSecundario,
    icono: ((T) -> ImageVector?)? = null
) {
    val colores = LocalLoreColors.current
    val reducir = LocalLorePreferencias.current.reducirAnimaciones

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        opciones.forEachIndexed { indice, opcion ->
            val activa = opcion == seleccionada
            val esPrimero = indice == 0
            val esUltimo = indice == opciones.lastIndex

            val radioIzqObjetivo = when {
                activa -> 24.dp
                esPrimero -> 22.dp
                else -> 8.dp
            }
            val radioDerObjetivo = when {
                activa -> 24.dp
                esUltimo -> 22.dp
                else -> 8.dp
            }

            val radioIzq by animateDpAsState(
                targetValue = radioIzqObjetivo,
                animationSpec = spring(stiffness = if (reducir) Spring.StiffnessHigh else Spring.StiffnessMediumLow),
                label = "connectedIzq"
            )
            val radioDer by animateDpAsState(
                targetValue = radioDerObjetivo,
                animationSpec = spring(stiffness = if (reducir) Spring.StiffnessHigh else Spring.StiffnessMediumLow),
                label = "connectedDer"
            )
            val fondoAnim by animateColorAsState(
                targetValue = if (activa) colorActivoFondo else colorInactivoFondo,
                label = "connectedFondo"
            )
            val textoAnim by animateColorAsState(
                targetValue = if (activa) colorActivoTexto else colorInactivoTexto,
                label = "connectedTexto"
            )

            val forma = RoundedCornerShape(
                topStart = radioIzq,
                bottomStart = radioIzq,
                topEnd = radioDer,
                bottomEnd = radioDer
            )

            val interactionSource = remember { MutableInteractionSource() }
            val iconoItem = icono?.invoke(opcion)

            Surface(
                onClick = { onSeleccionar(opcion) },
                interactionSource = interactionSource,
                shape = forma,
                color = fondoAnim,
                contentColor = textoAnim,
                border = if (colores.esAltoContraste) {
                    BorderStroke(colores.bordeSutilDp.dp, if (activa) colores.acentoOro else colores.borde)
                } else {
                    null
                },
                modifier = Modifier
                    .weight(1f)
                    .loreSpringPress(interactionSource, escalaPresionado = 0.97f)
                    .heightIn(min = 42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (iconoItem != null) {
                        Icon(
                            imageVector = iconoItem,
                            contentDescription = null,
                            tint = textoAnim,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = etiqueta(opcion),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activa) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = textoAnim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Píldora cromática para badges de racha, FOMO, dominio o etiquetas destacadas.
 */
@Composable
fun LoreDomainBadge(
    texto: String,
    colorFondo: Color,
    colorContenido: Color,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    colorBorde: Color? = null
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorFondo,
        contentColor = colorContenido,
        border = colorBorde?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icono != null) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colorContenido,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colorContenido,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tarjeta tonal M3 Expressive con radio amplio (20 dp o 28 dp) y borde reservado para destacados.
 */
@Composable
fun LoreExpressiveCard(
    modifier: Modifier = Modifier,
    radio: Dp = LoreRadios.Tarjeta,
    colorFondo: Color = LocalLoreColors.current.superficie,
    destacada: Boolean = false,
    colorBordeDestacado: Color = LocalLoreColors.current.acentoOro,
    elevacion: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colores = LocalLoreColors.current
    val borde = when {
        destacada -> BorderStroke(colores.bordeDestacadoDp.dp, colorBordeDestacado)
        colores.esAltoContraste -> BorderStroke(colores.bordeGrosorDp.dp, colores.borde)
        else -> BorderStroke(1.dp, colores.borde.copy(alpha = 0.55f))
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(radio),
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        border = borde,
        elevation = CardDefaults.cardElevation(defaultElevation = if (colores.esModoNocturno) 0.dp else elevacion),
        content = content
    )
}

/**
 * Emblema multicolor oficial de Google dibujado en Canvas para el botón de acceso rápido.
 */
@Composable
fun LoreGoogleLogo(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val trazo = size.minDimension * 0.21f
        val margen = trazo / 2f
        val diametro = size.minDimension - trazo
        val topLeft = Offset(margen, margen)
        val arcSize = Size(diametro, diametro)
        val estiloArco = Stroke(width = trazo, cap = StrokeCap.Butt)

        // Rojo superior
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = estiloArco
        )
        // Amarillo izquierdo
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = estiloArco
        )
        // Verde inferior
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = estiloArco
        )
        // Azul derecho
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -8f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = estiloArco
        )
        // Barra horizontal azul de la G
        val centroY = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, centroY),
            end = Offset(size.width - trazo * 0.12f, centroY),
            strokeWidth = trazo,
            cap = StrokeCap.Butt
        )
    }
}