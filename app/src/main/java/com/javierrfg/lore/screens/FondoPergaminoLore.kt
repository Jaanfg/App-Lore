package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javierrfg.lore.ui.theme.*

@Composable
fun FondoPergaminoLore(
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LorePergamino)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            val margenExterno = 12.dp.toPx()
            val margenInterno = 18.dp.toPx()

            drawRoundRect(
                color = LoreBordePiedra,
                topLeft = Offset(margenExterno, margenExterno),
                size = Size(size.width - margenExterno * 2, size.height - margenExterno * 2),
                cornerRadius = CornerRadius(18.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawRoundRect(
                color = LoreOroMedieval.copy(alpha = 0.4f),
                topLeft = Offset(margenInterno, margenInterno),
                size = Size(size.width - margenInterno * 2, size.height - margenInterno * 2),
                cornerRadius = CornerRadius(14.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        content()
    }
}

@Composable
fun DivisorMedieval() {
    Row(
        modifier = Modifier.fillMaxWidth(0.68f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.2.dp,
            color = LoreOroMedieval.copy(alpha = 0.65f)
        )
        Canvas(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(10.dp)
        ) {
            val path = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
            drawPath(path = path, color = LoreOroMedieval)
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.2.dp,
            color = LoreOroMedieval.copy(alpha = 0.65f)
        )
    }
}

@Composable
fun EtiquetaPilar(texto: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = LoreMarfil,
        border = BorderStroke(1.dp, LoreBordePiedra)
    ) {
        Text(
            text = texto,
            color = LoreAceroPizarra,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun loreTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LorePurpuraReal,
    unfocusedBorderColor = LoreBordePiedra,
    focusedLabelColor = LorePurpuraReal,
    unfocusedLabelColor = LoreAceroPizarra,
    focusedTextColor = LoreTintaNoche,
    unfocusedTextColor = LoreTintaNoche,
    cursorColor = LorePurpuraReal
)