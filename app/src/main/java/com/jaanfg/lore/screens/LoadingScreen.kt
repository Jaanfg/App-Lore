package com.jaanfg.lore.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaanfg.lore.ui.theme.LoreSplashBorde
import com.jaanfg.lore.ui.theme.LoreSplashCentro
import com.jaanfg.lore.ui.theme.LoreSplashFondo
import com.jaanfg.lore.ui.theme.LoreSplashOroBrillo
import com.jaanfg.lore.ui.theme.LoreSplashOroInicio
import com.jaanfg.lore.ui.theme.LoreSplashTexto
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.jaanfg.lore.R

@Composable
fun LoadingScreen(
    reducirAnimaciones: Boolean,
    onFinalizado: () -> Unit
) {
    val progreso = remember { Animatable(0f) }
    val escalaLogo = remember { Animatable(if (reducirAnimaciones) 1f else 0.90f) }
    val opacidadLogo = remember { Animatable(if (reducirAnimaciones) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducirAnimaciones) {
            launch {
                opacidadLogo.animateTo(1f, tween(durationMillis = 320))
            }
            launch {
                escalaLogo.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
            }
        }
        progreso.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducirAnimaciones) 260 else 920,
                easing = FastOutSlowInEasing
            )
        )
        delay(if (reducirAnimaciones) 60L else 130L)
        onFinalizado()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LoreSplashCentro,
                        LoreSplashFondo,
                        LoreSplashBorde
                    ),
                    radius = 950f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LoreSplashOroBrillo.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.logo_lore),
                    contentDescription = "Lore",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(168.dp)
                        .scale(escalaLogo.value)
                        .alpha(opacidadLogo.value)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progreso.value.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    LoreSplashOroInicio,
                                    LoreSplashOroBrillo
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Loading...",
                style = MaterialTheme.typography.labelLarge,
                color = LoreSplashTexto.copy(alpha = 0.90f),
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp
            )
        }
    }
}