package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.R
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AuthUiState

@Composable
fun VerificarCorreoScreen(
    authState: AuthUiState,
    onComprobarVerificacion: () -> Unit,
    onReenviarCorreo: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    FondoPergaminoLore {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_lore),
                contentDescription = loreTexto("Logotipo Lore", "Lore Logo"),
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(68.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(14.dp))
            DivisorMedieval()
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(grosorBorde, colores.acentoOro),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(colores.primarioSuave),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LoreIcons.Correo,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = loreTexto("Verifica tu correo", "Verify your email"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = loreTexto(
                            "Enviamos un enlace de confirmación a tu correo electrónico para activar tu cuenta de Lore:",
                            "We sent a confirmation link to your email address to activate your Lore account:"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoSecundario,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colores.primarioSuave,
                        border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = authState.correoUsuario,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colores.primario,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    Text(
                        text = loreTexto(
                            "Abre el enlace desde tu bandeja de entrada (o carpeta de spam) y luego presiona el botón de abajo.",
                            "Open the link from your inbox (or spam folder) and then tap the button below."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario,
                        textAlign = TextAlign.Center
                    )

                    if (authState.mensajeInfo != null) {
                        Surface(
                            color = colores.exitoSuave,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(grosorBorde, colores.exito),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                                Text(
                                    text = authState.mensajeInfo,
                                    color = colores.exito,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (authState.mensajeError != null) {
                        Surface(
                            color = colores.errorSuave,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(grosorBorde, colores.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LoreIcons.Advertencia, null, tint = colores.error, modifier = Modifier.size(18.dp))
                                Text(
                                    text = authState.mensajeError,
                                    color = colores.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onComprobarVerificacion,
                        enabled = !authState.cargando,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primario,
                            contentColor = colores.sobrePrimario
                        ),
                        border = BorderStroke(grosorBorde, colores.acentoOro),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (authState.cargando) {
                            CircularProgressIndicator(
                                color = colores.acentoOro,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(LoreIcons.Completado, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = loreTexto("Ya verifiqué mi correo", "I verified my email"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onReenviarCorreo,
                        enabled = !authState.cargando,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(grosorBorde, colores.primario),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(LoreIcons.Reintentar, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = loreTexto("Reenviar correo de verificación", "Resend verification email"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.primario
                        )
                    }

                    TextButton(
                        onClick = onCerrarSesion,
                        enabled = !authState.cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.CerrarSesion, null, tint = colores.error, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = loreTexto("Cerrar sesión / Cambiar cuenta", "Sign out / Switch account"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.error
                        )
                    }
                }
            }
        }
    }
}