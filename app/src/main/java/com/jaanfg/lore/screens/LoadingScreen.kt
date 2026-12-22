package com.jaanfg.lore.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaanfg.lore.R
import com.jaanfg.lore.ui.theme.LoreSplashBorde
import com.jaanfg.lore.ui.theme.LoreSplashCentro
import com.jaanfg.lore.ui.theme.LoreSplashFondo
import com.jaanfg.lore.ui.theme.LoreSplashOroBrillo
import com.jaanfg.lore.ui.theme.LoreSplashOroInicio
import com.jaanfg.lore.ui.theme.LoreSplashTexto
import com.jaanfg.lore.ui.theme.loreTexto
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoadingScreen(
    reducirAnimaciones: Boolean,
    onFinalizado: () -> Unit
) {
    val progreso = remember { Animatable(0f) }
    val escalaLogo = remember { Animatable(if (reducirAnimaciones) 1f else 0.86f) }
    val opacidadLogo = remember { Animatable(if (reducirAnimaciones) 1f else 0f) }

    val shimmerTransition = rememberInfiniteTransition(label = "loreShimmer")
    val desplazamientoBrillo by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "brilloDorado"
    )

    LaunchedEffect(Unit) {
        if (!reducirAnimaciones) {
            launch {
                opacidadLogo.animateTo(1f, tween(durationMillis = 260))
            }
            launch {
                escalaLogo.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }
        progreso.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducirAnimaciones) 200 else 680,
                easing = FastOutSlowInEasing
            )
        )
        delay(if (reducirAnimaciones) 40L else 90L)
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
                    radius = 1050f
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
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center
            ) {
                // Halo dorado ambiental
                Box(
                    modifier = Modifier
                        .size(204.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LoreSplashOroBrillo.copy(alpha = 0.28f),
                                    LoreSplashCentro.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Logo con destello dorado cruzado
                Image(
                    painter = painterResource(id = R.drawable.logo_lore),
                    contentDescription = "Lore",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(172.dp)
                        .scale(escalaLogo.value)
                        .alpha(opacidadLogo.value)
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            if (!reducirAnimaciones) {
                                val x = size.width * desplazamientoBrillo
                                val banda = size.width * 0.42f
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            LoreSplashOroBrillo.copy(alpha = 0.42f),
                                            Color.Transparent
                                        ),
                                        start = Offset(x - banda, 0f),
                                        end = Offset(x + banda, size.height)
                                    ),
                                    blendMode = BlendMode.SrcAtop
                                )
                            }
                        }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .width(216.dp)
                    .height(7.dp)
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
                text = loreTexto("Preparando tu semestre...", "Preparing your semester..."),
                style = MaterialTheme.typography.labelLarge,
                color = LoreSplashTexto.copy(alpha = 0.92f),
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}