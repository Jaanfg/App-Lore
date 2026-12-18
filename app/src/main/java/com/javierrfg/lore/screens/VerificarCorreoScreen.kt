package com.javierrfg.lore.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.R
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AuthUiState
import kotlinx.coroutines.delay

@Composable
fun VerificarCorreoScreen(
    authState: AuthUiState,
    onComprobarVerificacion: () -> Unit,
    onReenviarCorreo: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val context = LocalContext.current

    var segundosEsperaReenvio by remember { mutableIntStateOf(0) }
    var avisoCorreoNoInstalado by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(segundosEsperaReenvio) {
        if (segundosEsperaReenvio > 0) {
            delay(1000L)
            segundosEsperaReenvio -= 1
        }
    }

    FondoPergaminoLore(marcoDoble = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(vertical = 14.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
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
                border = BorderStroke(bordeDestacado, colores.acentoOro),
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
                        border = BorderStroke(bordeSutil, colores.primario.copy(alpha = 0.4f))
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
                        AvisoEstadoLore(mensaje = authState.mensajeInfo, esError = false)
                    }

                    if (authState.mensajeError != null) {
                        AvisoEstadoLore(mensaje = authState.mensajeError, esError = true)
                    }

                    if (avisoCorreoNoInstalado != null) {
                        AvisoEstadoLore(mensaje = avisoCorreoNoInstalado!!, esError = true)
                    }

                    Button(
                        onClick = {
                            avisoCorreoNoInstalado = null
                            onComprobarVerificacion()
                        },
                        enabled = !authState.cargando,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(bordeDestacado, colores.acentoOro),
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
                        onClick = {
                            avisoCorreoNoInstalado = null
                            val intentCorreo = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_APP_EMAIL)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            val abierto = runCatching { context.startActivity(intentCorreo) }.isSuccess
                            if (!abierto) {
                                avisoCorreoNoInstalado = if (esIngles) {
                                    "No email app found on this device. Open your inbox from the browser."
                                } else {
                                    "No encontramos una app de correo instalada. Abre tu bandeja desde el navegador."
                                }
                            }
                        },
                        enabled = !authState.cargando,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(bordeSutil, colores.borde),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colores.superficieSutil,
                            contentColor = colores.textoPrincipal
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(LoreIcons.Correo, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = loreTexto("Abrir app de correo", "Open email app"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            avisoCorreoNoInstalado = null
                            segundosEsperaReenvio = 60
                            onReenviarCorreo()
                        },
                        enabled = !authState.cargando && segundosEsperaReenvio == 0,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            bordeDestacado,
                            if (segundosEsperaReenvio == 0) colores.primario else colores.borde
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Reintentar,
                            contentDescription = null,
                            tint = if (segundosEsperaReenvio == 0) colores.primario else colores.textoSecundario,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (segundosEsperaReenvio > 0) {
                                loreTexto(
                                    "Reenviar en ${segundosEsperaReenvio}s",
                                    "Resend in ${segundosEsperaReenvio}s"
                                )
                            } else {
                                loreTexto("Reenviar correo de verificación", "Resend verification email")
                            },
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = if (segundosEsperaReenvio == 0) colores.primario else colores.textoSecundario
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