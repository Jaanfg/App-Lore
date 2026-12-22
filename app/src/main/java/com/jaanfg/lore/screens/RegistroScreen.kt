package com.jaanfg.lore.screens

import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.R
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.CatalogoTiendaGremio
import com.jaanfg.lore.model.DatosRegistroLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.PrivacidadPerfil
import com.jaanfg.lore.model.VisibilidadNombre
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.AuthUiState
import com.jaanfg.lore.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal val InstitucionesSugeridasLore: List<String> = listOf(
    "INACAP",
    "Duoc UC",
    "PUCV",
    "USM",
    "Universidad de Chile",
    "Pontificia Universidad Católica",
    "Universidad de Concepción",
    "USACH",
    "Universidad de Valparaíso",
    "Universidad Andrés Bello",
    "Universidad Adolfo Ibáñez",
    "Universidad Diego Portales",
    "Universidad San Sebastián",
    "Universidad Mayor",
    "Universidad Austral de Chile",
    "Universidad Católica del Norte",
    "Universidad de Talca",
    "AIEP",
    "IP Santo Tomás",
    "UNAM",
    "UBA"
)

internal val CarrerasSugeridasLore: List<String> = listOf(
    "Ingeniería en Informática",
    "Analista Programador",
    "Ingeniería Civil Industrial",
    "Ingeniería Comercial",
    "Ingeniería en Ciberseguridad",
    "Derecho",
    "Medicina",
    "Enfermería",
    "Psicología",
    "Arquitectura",
    "Diseño Gráfico",
    "Kinesiología",
    "Contador Auditor",
    "Pedagogía",
    "Periodismo"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(
    authState: AuthUiState,
    esCompletarPerfilGoogle: Boolean,
    onVerificarUsuario: (String) -> Unit,
    onResetearDisponibilidad: () -> Unit,
    onRegistrarLore: (String, DatosRegistroLore, String, String, Uri?) -> Unit,
    onCompletarPerfilGoogle: (DatosRegistroLore, Uri?) -> Unit,
    onIniciarConGoogle: (String) -> Unit,
    onErrorGoogle: (String) -> Unit,
    onVolverALogin: () -> Unit,
    onCerrarSesionGoogle: () -> Unit,
    onLimpiarError: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var pasoActual by remember(esCompletarPerfilGoogle) { mutableIntStateOf(if (esCompletarPerfilGoogle) 2 else 1) }

    var nombreUsuario by remember(authState.uid) { mutableStateOf(authState.datosPrivados.nombreUsuario) }
    var correoElectronico by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmarContrasena by remember { mutableStateOf("") }
    var mostrarPass by remember { mutableStateOf(false) }
    var mostrarConfirmar by remember { mutableStateOf(false) }

    var nombre by remember(authState.uid) { mutableStateOf(authState.datosPrivados.nombre) }
    var apellido by remember(authState.uid) { mutableStateOf(authState.datosPrivados.apellido) }
    var fechaNacimiento by remember(authState.uid) { mutableStateOf(authState.datosPrivados.fechaNacimiento) }
    var pais by remember(authState.uid) { mutableStateOf(authState.datosPrivados.pais.ifBlank { "Chile" }) }
    var ciudad by remember(authState.uid) { mutableStateOf(authState.datosPrivados.ciudad) }
    var carrera by remember(authState.uid) { mutableStateOf(authState.datosPrivados.carrera) }
    var institucion by remember(authState.uid) { mutableStateOf(authState.datosPrivados.institucion) }
    var fotoSeleccionadaUri by remember { mutableStateOf<Uri?>(null) }
    var privacidad by remember(authState.uid) { mutableStateOf(authState.datosPrivados.privacidad) }

    LaunchedEffect(authState.uid, authState.perfilCargado) {
        if (nombreUsuario.isBlank() && authState.datosPrivados.nombreUsuario.isNotBlank()) {
            nombreUsuario = authState.datosPrivados.nombreUsuario
        }
        if (nombre.isBlank() && authState.datosPrivados.nombre.isNotBlank()) {
            nombre = authState.datosPrivados.nombre
        }
        if (apellido.isBlank() && authState.datosPrivados.apellido.isNotBlank()) {
            apellido = authState.datosPrivados.apellido
        }
        if (fechaNacimiento.isBlank() && authState.datosPrivados.fechaNacimiento.isNotBlank()) {
            fechaNacimiento = authState.datosPrivados.fechaNacimiento
        }
        if (ciudad.isBlank() && authState.datosPrivados.ciudad.isNotBlank()) {
            ciudad = authState.datosPrivados.ciudad
        }
        if (carrera.isBlank() && authState.datosPrivados.carrera.isNotBlank()) {
            carrera = authState.datosPrivados.carrera
        }
        if (institucion.isBlank() && authState.datosPrivados.institucion.isNotBlank()) {
            institucion = authState.datosPrivados.institucion
        }
    }

    val edadCalculada = remember(fechaNacimiento, authState.datosPrivados.edad) {
        CatalogoTiendaGremio.calcularEdadDesdeFecha(fechaNacimiento)
            ?: authState.datosPrivados.edad.takeIf { it in 5..110 }
    }

    var errorLocal by remember { mutableStateOf<String?>(null) }
    var verificacionSolicitada by remember { mutableStateOf(false) }
    var mostrarCalendarioNacimiento by remember { mutableStateOf(false) }
    var alertaFaltantesUsuario by remember { mutableStateOf<List<String>?>(null) }
    var alertaFaltantesContrasena by remember { mutableStateOf<List<String>?>(null) }

    val selectorFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) fotoSeleccionadaUri = uri
    }

    val usuarioLimpio = remember(nombreUsuario) { AuthViewModel.limpiarNombreUsuario(nombreUsuario) }
    val faltantesUsuario = remember(usuarioLimpio, esIngles) { AuthViewModel.obtenerFaltantesUsuario(usuarioLimpio, esIngles) }
    val usuarioValido = faltantesUsuario.isEmpty()

    val faltantesContrasena = remember(contrasena, esIngles) { AuthViewModel.obtenerFaltantesContrasena(contrasena, esIngles) }
    val contrasenaValida = faltantesContrasena.isEmpty()
    val confirmarNoCoincide = confirmarContrasena.isNotEmpty() && contrasena != confirmarContrasena

    val correoLimpio = correoElectronico.trim()
    val correoValido = correoLimpio.isNotBlank() &&
            Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches()
    val errorVisible = errorLocal ?: authState.mensajeError
    val errorInlineVerificacion = if (
        verificacionSolicitada &&
        !authState.verificandoUsuario &&
        authState.usuarioDisponible == null
    ) {
        authState.mensajeError
    } else null

    alertaFaltantesUsuario?.let { faltantes ->
        DialogoFaltantesRequisitos(
            titulo = loreTexto("Requisitos del nombre de usuario", "Username requirements"),
            faltantes = faltantes,
            onCerrar = { alertaFaltantesUsuario = null }
        )
    }

    alertaFaltantesContrasena?.let { faltantes ->
        DialogoFaltantesRequisitos(
            titulo = loreTexto("Requisitos de la contraseña", "Password requirements"),
            faltantes = faltantes,
            onCerrar = { alertaFaltantesContrasena = null }
        )
    }

    if (mostrarCalendarioNacimiento) {
        val estadoPicker = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { mostrarCalendarioNacimiento = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        estadoPicker.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                            fechaNacimiento = String.format(
                                Locale.US,
                                "%02d-%02d-%04d",
                                cal.get(Calendar.DAY_OF_MONTH),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.YEAR)
                            )
                            errorLocal = null
                        }
                        mostrarCalendarioNacimiento = false
                    }
                ) {
                    Text(loreTexto("Aceptar", "Accept"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendarioNacimiento = false }) { Text(loreTexto("Cancelar", "Cancel")) }
            }
        ) {
            DatePicker(state = estadoPicker)
        }
    }

    FondoPergaminoLore(marcoDoble = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (colores.esModoNocturno) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colores.superficieElevada,
                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.28f))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_lore),
                        contentDescription = loreTexto("Logotipo Lore", "Lore Logo"),
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .fillMaxWidth(0.56f)
                            .height(52.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            } else {
                Image(
                    painter = painterResource(id = R.drawable.logo_lore),
                    contentDescription = loreTexto("Logotipo Lore", "Lore Logo"),
                    modifier = Modifier.fillMaxWidth(0.60f).height(60.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!esCompletarPerfilGoogle) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndicadorPasoRegistro("1", loreTexto("Cuenta", "Account"), pasoActual == 1, pasoActual > 1, Modifier.weight(1f))
                    IndicadorPasoRegistro("2", loreTexto("Tu Perfil", "Your Profile"), pasoActual == 2, false, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            LoreExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                radio = LoreRadios.Hero,
                colorFondo = colores.superficie,
                elevacion = 3.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    if (pasoActual == 1 && !esCompletarPerfilGoogle) {
                        Text(loreTexto("Crear Cuenta", "Create Account"), style = MaterialTheme.typography.headlineSmall, color = colores.textoPrincipal)

                        CampoNombreUsuarioConVerificacion(
                            nombreUsuario = nombreUsuario,
                            usuarioLimpio = usuarioLimpio,
                            usuarioValido = usuarioValido,
                            faltantesUsuario = faltantesUsuario,
                            verificandoUsuario = authState.verificandoUsuario,
                            usuarioDisponible = authState.usuarioDisponible,
                            errorVerificacion = errorInlineVerificacion,
                            onCambioUsuario = { nuevo ->
                                nombreUsuario = nuevo.replace(" ", "").removePrefix("@")
                                verificacionSolicitada = false
                                errorLocal = null
                                onLimpiarError()
                                onResetearDisponibilidad()
                            },
                            onVerificarClick = {
                                focusManager.clearFocus()
                                errorLocal = null
                                if (!usuarioValido) {
                                    alertaFaltantesUsuario = faltantesUsuario
                                } else {
                                    verificacionSolicitada = true
                                    onVerificarUsuario(usuarioLimpio)
                                }
                            },
                            onSiguienteCampo = { focusManager.moveFocus(FocusDirection.Down) }
                        )

                        OutlinedTextField(
                            value = correoElectronico,
                            onValueChange = { correoElectronico = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Correo electrónico *", "Email address *")) },
                            placeholder = { Text("nombre@correo.com") },
                            supportingText = {
                                Text(
                                    loreTexto(
                                        "Te enviaremos un enlace para verificar tu cuenta y recuperar tu contraseña.",
                                        "We'll send a link to verify your account and reset your password."
                                    )
                                )
                            },
                            leadingIcon = { Icon(LoreIcons.Correo, null, tint = colores.primario) },
                            isError = correoElectronico.isNotBlank() && !correoValido,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = contrasena,
                            onValueChange = { contrasena = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Contraseña *", "Password *")) },
                            leadingIcon = { Icon(LoreIcons.Contrasena, null, tint = colores.primario) },
                            trailingIcon = {
                                IconButton(onClick = { mostrarPass = !mostrarPass }) {
                                    Icon(if (mostrarPass) LoreIcons.OcultarContrasena else LoreIcons.VerContrasena, null, tint = colores.textoSecundario)
                                }
                            },
                            isError = contrasena.isNotEmpty() && !contrasenaValida,
                            visualTransformation = if (mostrarPass) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        PanelRequisitosContrasena(contrasena = contrasena)

                        OutlinedTextField(
                            value = confirmarContrasena,
                            onValueChange = { confirmarContrasena = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Confirmar contraseña *", "Confirm password *")) },
                            leadingIcon = { Icon(LoreIcons.Contrasena, null, tint = colores.primario) },
                            trailingIcon = {
                                IconButton(onClick = { mostrarConfirmar = !mostrarConfirmar }) {
                                    Icon(if (mostrarConfirmar) LoreIcons.OcultarContrasena else LoreIcons.VerContrasena, null, tint = colores.textoSecundario)
                                }
                            },
                            isError = confirmarNoCoincide,
                            supportingText = if (confirmarNoCoincide) {
                                { Text(loreTexto("Las contraseñas no coinciden.", "Passwords do not match."), color = colores.error) }
                            } else null,
                            visualTransformation = if (mostrarConfirmar) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (errorVisible != null && errorVisible != errorInlineVerificacion) {
                            AvisoEstadoLore(mensaje = errorVisible, esError = true)
                        }

                        LoreExpressivePrimaryButton(
                            texto = loreTexto("Siguiente: Tu Perfil", "Next: Your Profile"),
                            icono = LoreIcons.FlechaDerecha,
                            enabled = !authState.cargando,
                            onClick = {
                                focusManager.clearFocus()
                                when {
                                    !usuarioValido -> alertaFaltantesUsuario = faltantesUsuario
                                    authState.usuarioDisponible == false -> {
                                        errorLocal = if (esIngles) {
                                            "Username @$usuarioLimpio is already taken. Choose another one."
                                        } else {
                                            "El usuario @$usuarioLimpio ya está en uso. Elige otro nombre de usuario."
                                        }
                                    }
                                    !correoValido -> {
                                        errorLocal = if (esIngles) "Enter a valid personal email address." else "Ingresa un correo electrónico real y válido."
                                    }
                                    !contrasenaValida -> alertaFaltantesContrasena = faltantesContrasena
                                    contrasena != confirmarContrasena -> {
                                        errorLocal = if (esIngles) "Passwords do not match." else "Las contraseñas no coinciden."
                                    }
                                    else -> {
                                        errorLocal = null
                                        onLimpiarError()
                                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                                        pasoActual = 2
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colores.borde.copy(alpha = 0.8f))
                            Text(loreTexto("o continúa con", "or continue with"), style = MaterialTheme.typography.labelMedium, color = colores.textoSecundario)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colores.borde.copy(alpha = 0.8f))
                        }

                        LoreExpressiveTonalButton(
                            texto = loreTexto("Registrarse con Google", "Sign up with Google"),
                            enabled = !authState.cargando,
                            leadingContent = { LoreGoogleLogo(modifier = Modifier.size(20.dp)) },
                            onClick = {
                                focusManager.clearFocus()
                                errorLocal = null
                                onLimpiarError()
                                scope.launch {
                                    lanzarInicioConGoogle(context, esIngles, onIniciarConGoogle, onErrorGoogle)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        TextButton(
                            onClick = {
                                focusManager.clearFocus()
                                onResetearDisponibilidad()
                                onLimpiarError()
                                onVolverALogin()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = textoConNegrita(
                                    loreTexto("¿Ya tienes cuenta? **Iniciar sesión**", "Already have an account? **Sign in**"),
                                    colorDestacado = colores.primario
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colores.textoSecundario
                            )
                        }
                    } else {
                        Text(
                            text = if (esCompletarPerfilGoogle) loreTexto("Completa tu Perfil", "Complete Your Profile")
                            else loreTexto("Tus Datos de Aventurero", "Your Adventurer Profile"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colores.textoPrincipal
                        )

                        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val inicialesPreview = buildString {
                                nombre.trim().firstOrNull()?.let { append(it.uppercaseChar()) }
                                apellido.trim().firstOrNull()?.let { append(it.uppercaseChar()) }
                            }.ifBlank { usuarioLimpio.firstOrNull()?.uppercase() ?: "L" }

                            Box(modifier = Modifier.clickable { selectorFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                AvatarCircularLore(
                                    avatarModel = fotoSeleccionadaUri ?: authState.avatarParaMostrar,
                                    iniciales = inicialesPreview,
                                    tamano = 84.dp,
                                    colorBorde = colores.acentoOro,
                                    fondoIniciales = colores.primarioSuave,
                                    colorIniciales = colores.primario
                                )
                                Box(
                                    modifier = Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape).background(colores.primarioHero),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(LoreIcons.AgregarFoto, loreTexto("Elegir foto", "Pick photo"), tint = colores.sobrePrimarioHero, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(loreTexto("Foto de perfil (opcional)", "Profile photo (optional)"), style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                        }

                        if (esCompletarPerfilGoogle) {
                            CampoNombreUsuarioConVerificacion(
                                nombreUsuario = nombreUsuario,
                                usuarioLimpio = usuarioLimpio,
                                usuarioValido = usuarioValido,
                                faltantesUsuario = faltantesUsuario,
                                verificandoUsuario = authState.verificandoUsuario,
                                usuarioDisponible = authState.usuarioDisponible,
                                errorVerificacion = errorInlineVerificacion,
                                onCambioUsuario = { nuevo ->
                                    nombreUsuario = nuevo.replace(" ", "").removePrefix("@")
                                    verificacionSolicitada = false
                                    errorLocal = null
                                    onLimpiarError()
                                    onResetearDisponibilidad()
                                },
                                onVerificarClick = {
                                    focusManager.clearFocus()
                                    errorLocal = null
                                    if (!usuarioValido) {
                                        alertaFaltantesUsuario = faltantesUsuario
                                    } else {
                                        verificacionSolicitada = true
                                        onVerificarUsuario(usuarioLimpio)
                                    }
                                },
                                onSiguienteCampo = { focusManager.moveFocus(FocusDirection.Down) }
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nombre,
                                onValueChange = { nombre = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Nombre *", "First name *")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Next) }
                                ),
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = apellido,
                                onValueChange = { apellido = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Apellido *", "Last name *")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        CampoFechaNacimientoConEdadCalculada(
                            fechaNacimiento = fechaNacimiento,
                            edadCalculada = edadCalculada,
                            onCambioFecha = { nueva ->
                                fechaNacimiento = nueva
                                errorLocal = null
                                onLimpiarError()
                            },
                            onAbrirCalendario = { mostrarCalendarioNacimiento = true },
                            onSiguiente = { focusManager.moveFocus(FocusDirection.Down) }
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pais,
                                onValueChange = { pais = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("País *", "Country *")) },
                                leadingIcon = { Icon(LoreIcons.Pais, null, tint = colores.primario, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Next) }
                                ),
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ciudad,
                                onValueChange = { ciudad = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Ciudad *", "City *")) },
                                leadingIcon = { Icon(LoreIcons.Ciudad, null, tint = colores.primario, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        CampoConSugerenciasAcademicas(
                            valor = carrera,
                            onValorCambio = { carrera = it; errorLocal = null; onLimpiarError() },
                            etiqueta = loreTexto("Carrera *", "Major / Degree *"),
                            icono = LoreIcons.Asignatura,
                            sugerencias = CarrerasSugeridasLore,
                            imeAction = ImeAction.Next,
                            onAccionTeclado = { focusManager.moveFocus(FocusDirection.Down) }
                        )

                        CampoConSugerenciasAcademicas(
                            valor = institucion,
                            onValorCambio = { institucion = it; errorLocal = null; onLimpiarError() },
                            etiqueta = loreTexto("Institución *", "Institution *"),
                            icono = LoreIcons.Institucion,
                            sugerencias = InstitucionesSugeridasLore,
                            imeAction = ImeAction.Done,
                            onAccionTeclado = { focusManager.clearFocus() }
                        )

                        HorizontalDivider(color = colores.borde.copy(alpha = 0.7f))

                        SelectorPrivacidadCompacto(privacidad = privacidad, onCambio = { privacidad = it })

                        if (errorVisible != null && errorVisible != errorInlineVerificacion) {
                            AvisoEstadoLore(mensaje = errorVisible, esError = true)
                        }

                        if (!esCompletarPerfilGoogle && authState.usuarioDisponible == false) {
                            OutlinedButton(
                                onClick = {
                                    errorLocal = null
                                    onLimpiarError()
                                    pasoActual = 1
                                },
                                shape = CircleShape,
                                border = BorderStroke(bordeDestacado, colores.primario),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = loreTexto("Cambiar @usuario en Paso 1", "Change @username in Step 1"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.primario
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!esCompletarPerfilGoogle) {
                                LoreExpressiveTonalButton(
                                    texto = loreTexto("Atrás", "Back"),
                                    enabled = !authState.cargando,
                                    colorFondo = colores.superficieSutil,
                                    colorContenido = colores.textoPrincipal,
                                    colorBorde = colores.borde,
                                    onClick = {
                                        errorLocal = null
                                        onLimpiarError()
                                        pasoActual = 1
                                    },
                                    modifier = Modifier.weight(0.78f)
                                )
                            } else {
                                LoreExpressiveTonalButton(
                                    texto = loreTexto("Salir", "Cancel"),
                                    enabled = !authState.cargando,
                                    colorFondo = colores.errorSuave,
                                    colorContenido = colores.error,
                                    colorBorde = colores.error.copy(alpha = 0.7f),
                                    onClick = onCerrarSesionGoogle,
                                    modifier = Modifier.weight(0.78f)
                                )
                            }

                            LoreExpressivePrimaryButton(
                                texto = if (esCompletarPerfilGoogle) loreTexto("Guardar Perfil", "Save Profile")
                                else loreTexto("Crear Cuenta", "Create Account"),
                                enabled = !authState.cargando,
                                cargando = authState.cargando,
                                onClick = {
                                    focusManager.clearFocus()
                                    if (!usuarioValido) {
                                        alertaFaltantesUsuario = faltantesUsuario
                                        return@LoreExpressivePrimaryButton
                                    }
                                    if (authState.usuarioDisponible == false) {
                                        errorLocal = if (esIngles) {
                                            "Username @$usuarioLimpio is already taken. Choose another one."
                                        } else {
                                            "El usuario @$usuarioLimpio ya está en uso. Elige otro nombre de usuario."
                                        }
                                        return@LoreExpressivePrimaryButton
                                    }
                                    val edadFinal = edadCalculada ?: 0
                                    if (edadFinal !in 5..110) {
                                        errorLocal = if (esIngles) {
                                            "Enter a valid birth date (dd-mm-yyyy) to calculate your age."
                                        } else {
                                            "Ingresa una fecha de nacimiento válida (dd-mm-aaaa) para calcular tu edad."
                                        }
                                        return@LoreExpressivePrimaryButton
                                    }
                                    val datos = DatosRegistroLore(
                                        nombreUsuario = usuarioLimpio,
                                        nombre = nombre.trim(),
                                        apellido = apellido.trim(),
                                        fechaNacimiento = fechaNacimiento.trim(),
                                        edad = edadFinal,
                                        pais = pais.trim(),
                                        ciudad = ciudad.trim(),
                                        carrera = carrera.trim(),
                                        institucion = institucion.trim(),
                                        privacidad = privacidad
                                    )
                                    errorLocal = null
                                    if (esCompletarPerfilGoogle) onCompletarPerfilGoogle(datos, fotoSeleccionadaUri)
                                    else onRegistrarLore(correoLimpio, datos, contrasena, confirmarContrasena, fotoSeleccionadaUri)
                                },
                                modifier = Modifier.weight(1.42f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Campo de fecha de nacimiento con cálculo automático de edad en píldora (sin campo manual redundante).
 */
@Composable
internal fun CampoFechaNacimientoConEdadCalculada(
    fechaNacimiento: String,
    edadCalculada: Int?,
    onCambioFecha: (String) -> Unit,
    onAbrirCalendario: () -> Unit,
    onSiguiente: () -> Unit
) {
    val colores = LocalLoreColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = fechaNacimiento,
            onValueChange = onCambioFecha,
            label = { Text(loreTexto("Nacimiento *", "Birth date *")) },
            placeholder = { Text("dd-mm-aaaa") },
            trailingIcon = {
                IconButton(onClick = onAbrirCalendario) {
                    Icon(LoreIcons.Cumpleanos, loreTexto("Elegir fecha", "Pick date"), tint = colores.primario)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onSiguiente() }),
            shape = RoundedCornerShape(LoreRadios.Campo),
            colors = loreTextFieldColors(),
            modifier = Modifier.weight(1f)
        )

        Surface(
            shape = RoundedCornerShape(LoreRadios.Campo),
            color = if (edadCalculada != null) colores.primarioSuave else colores.superficieSutil,
            border = BorderStroke(
                1.dp,
                if (edadCalculada != null) colores.primario.copy(alpha = 0.45f) else colores.borde
            ),
            modifier = Modifier
                .padding(top = 6.dp)
                .height(54.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = edadCalculada?.toString() ?: "--",
                    style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (edadCalculada != null) colores.primario else colores.textoSecundario
                )
                Text(
                    text = loreTexto("años", "yrs"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario
                )
            }
        }
    }
}

/**
 * Campo con autocompletado rápido en chips para Universidades/IPs de Chile y Carreras, manteniendo texto libre.
 */
@Composable
internal fun CampoConSugerenciasAcademicas(
    valor: String,
    onValorCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    sugerencias: List<String>,
    imeAction: ImeAction,
    onAccionTeclado: () -> Unit
) {
    val colores = LocalLoreColors.current
    val consulta = valor.trim()
    val coincidencias = remember(consulta, sugerencias) {
        if (consulta.isBlank()) {
            sugerencias.take(6)
        } else {
            val yaExacta = sugerencias.any { it.equals(consulta, ignoreCase = true) }
            if (yaExacta) emptyList()
            else sugerencias.filter { it.contains(consulta, ignoreCase = true) }.take(5)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = valor,
            onValueChange = onValorCambio,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(icono, null, tint = colores.primario) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onAccionTeclado() },
                onDone = { onAccionTeclado() }
            ),
            shape = RoundedCornerShape(LoreRadios.Campo),
            colors = loreTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (coincidencias.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                coincidencias.forEach { opcion ->
                    Surface(
                        onClick = { onValorCambio(opcion) },
                        shape = CircleShape,
                        color = colores.primarioSuave.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = opcion,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colores.primario,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoFaltantesRequisitos(
    titulo: String,
    faltantes: List<String>,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    AlertDialog(
        onDismissRequest = onCerrar,
        shape = RoundedCornerShape(LoreRadios.Hero),
        containerColor = colores.superficieElevada,
        icon = { Icon(LoreIcons.Advertencia, null, tint = colores.error) },
        title = { Text(titulo, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    loreTexto("No puedes continuar hasta completar todos estos requisitos:", "You cannot continue until you meet all of these requirements:"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )
                faltantes.forEach { requisito ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(LoreIcons.Error, null, tint = colores.error, modifier = Modifier.size(16.dp))
                        Text(requisito, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colores.error)
                    }
                }
            }
        },
        confirmButton = {
            LoreExpressivePrimaryButton(
                texto = loreTexto("Entendido", "Got it"),
                altura = 44.dp,
                onClick = onCerrar
            )
        }
    )
}

@Composable
private fun CampoNombreUsuarioConVerificacion(
    nombreUsuario: String,
    usuarioLimpio: String,
    usuarioValido: Boolean,
    faltantesUsuario: List<String>,
    verificandoUsuario: Boolean,
    usuarioDisponible: Boolean?,
    errorVerificacion: String?,
    onCambioUsuario: (String) -> Unit,
    onVerificarClick: () -> Unit,
    onSiguienteCampo: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeDestacado = colores.bordeDestacadoDp.dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = nombreUsuario,
                onValueChange = onCambioUsuario,
                label = { Text(loreTexto("Nombre de usuario *", "Username *")) },
                prefix = { Text("@", color = colores.primario, fontWeight = FontWeight.Bold) },
                isError = (nombreUsuario.isNotBlank() && !usuarioValido) || usuarioDisponible == false,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onSiguienteCampo() }),
                shape = RoundedCornerShape(LoreRadios.Campo),
                colors = loreTextFieldColors(),
                modifier = Modifier.weight(1f)
            )

            OutlinedButton(
                onClick = onVerificarClick,
                enabled = !verificandoUsuario && nombreUsuario.isNotBlank(),
                shape = RoundedCornerShape(LoreRadios.Campo),
                border = BorderStroke(bordeDestacado, colores.primario),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .height(56.dp)
            ) {
                if (verificandoUsuario) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.primario)
                } else {
                    Text(loreTexto("Verificar", "Check"), style = MaterialTheme.typography.labelMedium, color = colores.primario)
                }
            }
        }

        PanelRequisitosUsuario(usuario = usuarioLimpio, faltantes = faltantesUsuario)

        if (usuarioValido && usuarioDisponible != null) {
            val disponible = usuarioDisponible == true
            val colorEstado = if (disponible) colores.exito else colores.error
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(LoreRadios.Chip),
                color = if (disponible) colores.exitoSuave else colores.errorSuave,
                border = BorderStroke(1.dp, colorEstado.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (disponible) LoreIcons.Completado else LoreIcons.Advertencia,
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = textoConNegrita(
                            texto = if (disponible) {
                                loreTexto("Usuario disponible: **@$usuarioLimpio**", "Username available: **@$usuarioLimpio**")
                            } else {
                                loreTexto("Ya está en uso: **@$usuarioLimpio**. Elige otro.", "Already taken: **@$usuarioLimpio**. Choose another.")
                            },
                            colorDestacado = colorEstado
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoPrincipal
                    )
                }
            }
        } else if (usuarioValido && !errorVerificacion.isNullOrBlank()) {
            AvisoEstadoLore(mensaje = errorVerificacion, esError = true)
        }
    }
}

@Composable
private fun PanelRequisitosUsuario(usuario: String, faltantes: List<String>) {
    val colores = LocalLoreColors.current
    if (usuario.isBlank()) {
        Text(
            text = loreTexto(
                "3 a 20 caracteres, sin espacios. Debe ser único en Lore.",
                "3 to 20 characters, no spaces. Must be unique in Lore."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colores.textoSecundario
        )
        return
    }
    if (faltantes.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(LoreRadios.Chip),
            color = colores.errorSuave,
            border = BorderStroke(colores.bordeSutilDp.dp, colores.error)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(LoreIcons.Advertencia, null, tint = colores.error, modifier = Modifier.size(16.dp))
                    Text(loreTexto("Revisa tu usuario:", "Check your username:"), style = MaterialTheme.typography.labelMedium, color = colores.error)
                }
                faltantes.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall, color = colores.error)
                }
            }
        }
    }
}

@Composable
private fun PanelRequisitosContrasena(contrasena: String) {
    val colores = LocalLoreColors.current
    val tieneLongitud = contrasena.length >= 8
    val tieneMayuscula = contrasena.any { it in 'A'..'Z' }
    val tieneMinuscula = contrasena.any { it in 'a'..'z' }
    val tieneNumero = contrasena.any { it in '0'..'9' }
    val tieneSigno = contrasena.any { c -> !c.isLetterOrDigit() && !c.isWhitespace() }
    val tieneEspacios = contrasena.any { it.isWhitespace() }

    val cumplidos = listOf(tieneLongitud, tieneMayuscula, tieneMinuscula, tieneNumero, tieneSigno).count { it }
    val progreso = if (contrasena.isEmpty()) 0f else cumplidos / 5f
    val todoCumplido = cumplidos == 5 && !tieneEspacios

    val colorBarra = when {
        todoCumplido -> colores.exito
        tieneEspacios || (contrasena.isNotEmpty() && cumplidos <= 2) -> colores.error
        else -> colores.acentoOro
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(LoreRadios.Campo),
        color = if (todoCumplido) colores.exitoSuave else colores.superficieSutil,
        border = BorderStroke(
            colores.bordeSutilDp.dp,
            when {
                todoCumplido -> colores.exito.copy(alpha = 0.7f)
                tieneEspacios -> colores.error
                else -> colores.borde.copy(alpha = 0.7f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (todoCumplido) {
                        loreTexto("Contraseña segura", "Strong password")
                    } else {
                        loreTexto("Requisitos de la contraseña", "Password requirements")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (todoCumplido) colores.exito else colores.textoPrincipal
                )
                Text(
                    text = "$cumplidos/5",
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = if (todoCumplido) colores.exito else colores.textoSecundario
                )
            }

            BarraProgresoLore(
                progreso = progreso,
                alto = 6.dp,
                colorIndicador = colorBarra,
                colorRiel = colores.borde.copy(alpha = 0.45f)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilaRequisitoContrasena(
                    etiqueta = loreTexto("8+ caracteres", "8+ characters"),
                    cumplido = tieneLongitud,
                    usuarioEscribio = contrasena.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
                FilaRequisitoContrasena(
                    etiqueta = loreTexto("1 mayúscula (A-Z)", "1 uppercase (A-Z)"),
                    cumplido = tieneMayuscula,
                    usuarioEscribio = contrasena.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilaRequisitoContrasena(
                    etiqueta = loreTexto("1 minúscula (a-z)", "1 lowercase (a-z)"),
                    cumplido = tieneMinuscula,
                    usuarioEscribio = contrasena.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
                FilaRequisitoContrasena(
                    etiqueta = loreTexto("1 número (0-9)", "1 number (0-9)"),
                    cumplido = tieneNumero,
                    usuarioEscribio = contrasena.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }

            FilaRequisitoContrasena(
                etiqueta = loreTexto("1 signo (ej. ! @ # $ % _ .)", "1 symbol (e.g. ! @ # $ % _ .)"),
                cumplido = tieneSigno,
                usuarioEscribio = contrasena.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )

            if (tieneEspacios) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(LoreIcons.Error, null, tint = colores.error, modifier = Modifier.size(14.dp))
                    Text(
                        loreTexto("No puede contener espacios", "Cannot contain spaces"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.error
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaRequisitoContrasena(
    etiqueta: String,
    cumplido: Boolean,
    usuarioEscribio: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val icono = when {
        cumplido -> LoreIcons.Completado
        usuarioEscribio -> LoreIcons.Error
        else -> LoreIcons.SinCheck
    }
    val color = when {
        cumplido -> colores.exito
        usuarioEscribio -> colores.error
        else -> colores.textoSecundario
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (cumplido) FontWeight.SemiBold else FontWeight.Normal,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IndicadorPasoRegistro(
    numero: String,
    etiqueta: String,
    activo: Boolean,
    completado: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = when {
            activo -> colores.primarioHero
            completado -> colores.exitoSuave
            else -> colores.superficie
        },
        border = BorderStroke(
            if (activo) colores.bordeDestacadoDp.dp else colores.bordeSutilDp.dp,
            when {
                activo -> colores.acentoOro
                completado -> colores.exito
                else -> colores.borde.copy(alpha = 0.7f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (completado) "✓ $etiqueta" else "$numero. $etiqueta",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    activo -> colores.sobrePrimarioHero
                    completado -> colores.exito
                    else -> colores.textoSecundario
                }
            )
        }
    }
}

/**
 * Controles de privacidad con Connected Button Group (sin etiquetas cortadas).
 */
@Composable
internal fun SelectorPrivacidadCompacto(
    privacidad: PrivacidadPerfil,
    onCambio: (PrivacidadPerfil) -> Unit
) {
    val colores = LocalLoreColors.current
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(LoreIcons.Seguridad, null, tint = colores.primario, modifier = Modifier.size(20.dp))
            Text(loreTexto("Privacidad frente a otros usuarios", "Privacy for other users"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
        }

        Text(
            loreTexto("Tu fecha de nacimiento, correo, monedas, llaves y escudos son siempre privados.", "Your birth date, email, coins, keys, and shields are always private."),
            style = MaterialTheme.typography.bodySmall,
            color = colores.textoSecundario
        )

        Text(loreTexto("Nombre visible para amigos:", "Name visible to friends:"), style = MaterialTheme.typography.labelMedium, color = colores.textoPrincipal)

        LoreConnectedButtonGroup(
            opciones = VisibilidadNombre.entries,
            seleccionada = privacidad.visibilidadNombre,
            etiqueta = { opcion ->
                val base = if (esIngles) opcion.en else opcion.es
                when {
                    base.contains("@") -> if (esIngles) "@handle" else "@usuario"
                    base.contains("completo", ignoreCase = true) || base.contains("full", ignoreCase = true) ->
                        if (esIngles) "Full" else "Completo"
                    base.contains("nombre", ignoreCase = true) || base.contains("first", ignoreCase = true) ->
                        if (esIngles) "First" else "Nombre"
                    else -> base
                }
            },
            onSeleccionar = { onCambio(privacidad.copy(visibilidadNombre = it)) },
            colorActivoFondo = colores.primarioHero,
            colorActivoTexto = colores.sobrePrimarioHero
        )

        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar mi edad (nunca fecha de nacimiento)", "Show my age (never birth date)"),
            marcado = privacidad.mostrarEdad,
            onCambio = { onCambio(privacidad.copy(mostrarEdad = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar país", "Show country"),
            marcado = privacidad.mostrarPais,
            onCambio = { onCambio(privacidad.copy(mostrarPais = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar ciudad", "Show city"),
            marcado = privacidad.mostrarCiudad,
            onCambio = { onCambio(privacidad.copy(mostrarCiudad = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar institución", "Show institution"),
            marcado = privacidad.mostrarInstitucion,
            onCambio = { onCambio(privacidad.copy(mostrarInstitucion = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar carrera", "Show major"),
            marcado = privacidad.mostrarCarrera,
            onCambio = { onCambio(privacidad.copy(mostrarCarrera = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar asignaturas", "Show subjects"),
            marcado = privacidad.mostrarAsignaturas,
            onCambio = { onCambio(privacidad.copy(mostrarAsignaturas = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar estadísticas de uso (nivel, XP, racha)", "Show usage stats (level, XP, streak)"),
            marcado = privacidad.mostrarEstadisticas,
            onCambio = { onCambio(privacidad.copy(mostrarEstadisticas = it)) }
        )
        FilaCheckPrivacidad(
            etiqueta = loreTexto("Mostrar trofeos obtenidos", "Show earned trophies"),
            marcado = privacidad.mostrarTrofeos,
            onCambio = { onCambio(privacidad.copy(mostrarTrofeos = it)) }
        )
    }
}

@Composable
private fun FilaCheckPrivacidad(etiqueta: String, marcado: Boolean, onCambio: (Boolean) -> Unit) {
    val colores = LocalLoreColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCambio(!marcado) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = colores.textoPrincipal, modifier = Modifier.weight(1f))
        Switch(
            checked = marcado,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colores.sobrePrimario,
                checkedTrackColor = colores.primario,
                uncheckedBorderColor = colores.borde
            )
        )
    }
}