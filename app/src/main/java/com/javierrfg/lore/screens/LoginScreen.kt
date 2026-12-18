package com.javierrfg.lore.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.javierrfg.lore.R
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AuthUiState
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authState: AuthUiState,
    onIniciarSesion: (String, String) -> Unit,
    onRecuperarContrasena: (String) -> Unit,
    onIniciarConGoogle: (String) -> Unit,
    onErrorGoogle: (String) -> Unit,
    onIrARegistro: () -> Unit,
    onLimpiarError: () -> Unit,
    onLimpiarInfo: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var correoOUsuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var mostrarContrasena by remember { mutableStateOf(false) }

    var mostrarDialogoRecuperacion by remember { mutableStateOf(false) }
    var campoRecuperacion by remember { mutableStateOf("") }

    if (mostrarDialogoRecuperacion) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoRecuperacion = false },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.Correo, null, tint = colores.primario) },
            title = {
                Text(
                    text = loreTexto("Recuperar contraseña", "Reset password"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = loreTexto(
                            "Ingresa tu correo electrónico o @usuario Lore. Te enviaremos un enlace oficial para crear una nueva contraseña.",
                            "Enter your email or Lore @username. We will send an official link to set a new password."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                    OutlinedTextField(
                        value = campoRecuperacion,
                        onValueChange = { campoRecuperacion = it },
                        label = { Text(loreTexto("Correo o @usuario", "Email or @username")) },
                        leadingIcon = { Icon(LoreIcons.Correo, null, tint = colores.primario) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (campoRecuperacion.trim().isNotEmpty() && !authState.cargando) {
                                    mostrarDialogoRecuperacion = false
                                    onRecuperarContrasena(campoRecuperacion.trim())
                                }
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoRecuperacion = false
                        onRecuperarContrasena(campoRecuperacion.trim())
                    },
                    enabled = campoRecuperacion.trim().isNotEmpty() && !authState.cargando,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    )
                ) {
                    Text(
                        text = loreTexto("Enviar enlace", "Send link"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoRecuperacion = false }) {
                    Text(loreTexto("Cancelar", "Cancel"))
                }
            }
        )
    }

    FondoPergaminoLore(marcoDoble = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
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
                    .fillMaxWidth(0.82f)
                    .height(92.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = loreTexto(
                    "Gestiona tus estudios como una aventura",
                    "Turn your studies into an adventure"
                ),
                style = MaterialTheme.typography.titleSmall,
                color = colores.textoPrincipal,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            DivisorMedieval()

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(bordeSutil, colores.borde),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = loreTexto("Iniciar Sesión", "Sign In"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colores.textoPrincipal
                    )

                    OutlinedTextField(
                        value = correoOUsuario,
                        onValueChange = {
                            correoOUsuario = it
                            onLimpiarError()
                            onLimpiarInfo()
                        },
                        label = {
                            Text(loreTexto("Usuario Lore o correo", "Lore username or email"))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = LoreIcons.Correo,
                                contentDescription = null,
                                tint = colores.primario
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OutlinedTextField(
                            value = contrasena,
                            onValueChange = {
                                contrasena = it
                                onLimpiarError()
                                onLimpiarInfo()
                            },
                            label = { Text(loreTexto("Contraseña", "Password")) },
                            leadingIcon = {
                                Icon(
                                    imageVector = LoreIcons.Contrasena,
                                    contentDescription = null,
                                    tint = colores.primario
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { mostrarContrasena = !mostrarContrasena }) {
                                    Icon(
                                        imageVector = if (mostrarContrasena) {
                                            LoreIcons.OcultarContrasena
                                        } else {
                                            LoreIcons.VerContrasena
                                        },
                                        contentDescription = loreTexto(
                                            "Mostrar u ocultar contraseña",
                                            "Show or hide password"
                                        ),
                                        tint = colores.textoSecundario
                                    )
                                }
                            },
                            visualTransformation = if (mostrarContrasena) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (!authState.cargando) {
                                        onIniciarSesion(correoOUsuario.trim(), contrasena)
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onLimpiarError()
                                    onLimpiarInfo()
                                    campoRecuperacion = correoOUsuario.trim()
                                    mostrarDialogoRecuperacion = true
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = loreTexto("¿Olvidaste tu contraseña?", "Forgot your password?"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.primario
                                )
                            }
                        }
                    }

                    if (authState.mensajeInfo != null) {
                        AvisoEstadoLore(mensaje = authState.mensajeInfo, esError = false)
                    }

                    if (authState.mensajeError != null) {
                        AvisoEstadoLore(mensaje = authState.mensajeError, esError = true)
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onIniciarSesion(correoOUsuario.trim(), contrasena)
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
                            Text(
                                text = loreTexto("Ingresar", "Sign In"),
                                style = MaterialTheme.typography.labelLarge,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = colores.borde)
                        Text(
                            text = loreTexto("o", "or"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = colores.borde)
                    }

                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            onLimpiarError()
                            onLimpiarInfo()
                            scope.launch {
                                lanzarInicioConGoogle(
                                    context = context,
                                    esIngles = esIngles,
                                    onTokenObtenido = onIniciarConGoogle,
                                    onError = onErrorGoogle
                                )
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
                        Icon(
                            imageVector = LoreIcons.Cuenta,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = loreTexto("Continuar con Google", "Continue with Google"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            onLimpiarError()
                            onLimpiarInfo()
                            onIrARegistro()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = loreTexto(
                                "¿No tienes cuenta? Regístrate aquí",
                                "Don't have an account? Register here"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.primario
                        )
                    }
                }
            }
        }
    }
}

internal suspend fun lanzarInicioConGoogle(
    context: Context,
    esIngles: Boolean,
    onTokenObtenido: (String) -> Unit,
    onError: (String) -> Unit
) {
    val webClientId = runCatching { context.getString(R.string.lore_web_client_id) }.getOrDefault("")
    if (webClientId.isBlank()) {
        onError(
            if (esIngles) "Google Sign-In is temporarily unavailable."
            else "El acceso con Google no está disponible en este momento."
        )
        return
    }

    val actividad = context.encontrarActivity()
    if (actividad == null) {
        onError(
            if (esIngles) "Could not launch Google Sign-In." else "No se pudo abrir la ventana de Google."
        )
        return
    }

    try {
        val credentialManager = CredentialManager.create(actividad)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val resultado = credentialManager.getCredential(
            request = request,
            context = actividad
        )
        val credencial = resultado.credential
        if (credencial is CustomCredential &&
            credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credencial.data)
            onTokenObtenido(googleCred.idToken)
        } else {
            onError(
                if (esIngles) "Invalid Google credential." else "Credencial de Google no válida."
            )
        }
    } catch (_: GetCredentialCancellationException) {
        // El usuario cerró el selector voluntariamente; no muestra error
    } catch (_: NoCredentialException) {
        onError(
            if (esIngles) {
                "No Google account available on this device. Add one in Android Settings."
            } else {
                "No hay ninguna cuenta de Google configurada en este dispositivo. Agrega una en Ajustes de Android."
            }
        )
    } catch (e: GetCredentialException) {
        onError(
            e.errorMessage?.toString()
                ?: if (esIngles) "Could not sign in with Google." else "No se pudo iniciar sesión con Google."
        )
    } catch (e: Exception) {
        onError(
            e.localizedMessage
                ?: if (esIngles) "Unexpected error with Google Sign-In." else "Error inesperado al conectar con Google."
        )
    }
}

private tailrec fun Context.encontrarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.encontrarActivity()
    else -> null
}