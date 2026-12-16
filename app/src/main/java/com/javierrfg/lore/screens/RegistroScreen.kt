package com.javierrfg.lore.screens

import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.R
import com.javierrfg.lore.model.CatalogoTiendaGremio
import com.javierrfg.lore.model.DatosRegistroLore
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.model.PrivacidadPerfil
import com.javierrfg.lore.model.VisibilidadNombre
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AuthUiState
import com.javierrfg.lore.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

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
    val grosorBorde = colores.bordeGrosorDp.dp
    val esIngles = LocalLorePreferencias.current.idioma == IdiomaLore.INGLES
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pasoActual by remember(esCompletarPerfilGoogle) { mutableIntStateOf(if (esCompletarPerfilGoogle) 2 else 1) }

    var nombreUsuario by remember(authState.datosPrivados.nombreUsuario) { mutableStateOf(authState.datosPrivados.nombreUsuario) }
    var correoElectronico by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmarContrasena by remember { mutableStateOf("") }
    var mostrarPass by remember { mutableStateOf(false) }
    var mostrarConfirmar by remember { mutableStateOf(false) }

    var nombre by remember(authState.datosPrivados.nombre) { mutableStateOf(authState.datosPrivados.nombre) }
    var apellido by remember(authState.datosPrivados.apellido) { mutableStateOf(authState.datosPrivados.apellido) }
    var fechaNacimiento by remember(authState.datosPrivados.fechaNacimiento) { mutableStateOf(authState.datosPrivados.fechaNacimiento) }
    var edadTexto by remember(authState.datosPrivados.edad) { mutableStateOf(if (authState.datosPrivados.edad > 0) "${authState.datosPrivados.edad}" else "") }
    var pais by remember(authState.datosPrivados.pais) { mutableStateOf(authState.datosPrivados.pais.ifBlank { "Chile" }) }
    var ciudad by remember(authState.datosPrivados.ciudad) { mutableStateOf(authState.datosPrivados.ciudad) }
    var carrera by remember(authState.datosPrivados.carrera) { mutableStateOf(authState.datosPrivados.carrera) }
    var institucion by remember(authState.datosPrivados.institucion) { mutableStateOf(authState.datosPrivados.institucion) }
    var fotoSeleccionadaUri by remember { mutableStateOf<Uri?>(null) }
    var privacidad by remember(authState.datosPrivados.privacidad) { mutableStateOf(authState.datosPrivados.privacidad) }

    var errorLocal by remember { mutableStateOf<String?>(null) }
    var mostrarCalendarioNacimiento by remember { mutableStateOf(false) }
    var alertaFaltantesUsuario by remember { mutableStateOf<List<String>?>(null) }

    val selectorFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) fotoSeleccionadaUri = uri
    }

    val usuarioLimpio = remember(nombreUsuario) { AuthViewModel.limpiarNombreUsuario(nombreUsuario) }
    val faltantesUsuario = remember(usuarioLimpio, esIngles) { AuthViewModel.obtenerFaltantesUsuario(usuarioLimpio, esIngles) }
    val usuarioValido = faltantesUsuario.isEmpty()
    val correoLimpio = correoElectronico.trim()
    val correoValido = correoLimpio.isNotBlank() &&
            Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches() &&
            !correoLimpio.endsWith(AuthViewModel.DOMINIO_LORE, ignoreCase = true)
    val errorVisible = errorLocal ?: authState.mensajeError

    alertaFaltantesUsuario?.let { faltantes ->
        AlertDialog(
            onDismissRequest = { alertaFaltantesUsuario = null },
            containerColor = colores.superficie,
            icon = { Icon(LoreIcons.Advertencia, null, tint = colores.error) },
            title = { Text(loreTexto("Requisitos del nombre de usuario", "Username requirements"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal) },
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
                Button(
                    onClick = { alertaFaltantesUsuario = null },
                    colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario)
                ) {
                    Text(loreTexto("Entendido", "Got it"), style = MaterialTheme.typography.labelLarge)
                }
            }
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
                            val texto = String.format(Locale.US, "%02d-%02d-%04d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))
                            fechaNacimiento = texto
                            CatalogoTiendaGremio.calcularEdadDesdeFecha(texto)?.let { edadTexto = "$it" }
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

    FondoPergaminoLore {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_lore),
                contentDescription = loreTexto("Logotipo Lore", "Lore Logo"),
                modifier = Modifier.fillMaxWidth(0.68f).height(68.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(10.dp))
            DivisorMedieval()
            Spacer(modifier = Modifier.height(16.dp))

            if (!esCompletarPerfilGoogle) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndicadorPasoRegistro("1", loreTexto("Cuenta", "Account"), pasoActual == 1, pasoActual > 1, Modifier.weight(1f))
                    IndicadorPasoRegistro("2", loreTexto("Tu Perfil", "Your Profile"), pasoActual == 2, false, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(grosorBorde, colores.borde),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (pasoActual == 1 && !esCompletarPerfilGoogle) {
                        Text(loreTexto("Crear Cuenta", "Create Account"), style = MaterialTheme.typography.headlineSmall, color = colores.textoPrincipal)

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nombreUsuario,
                                onValueChange = {
                                    nombreUsuario = it.replace(" ", "")
                                    errorLocal = null
                                    onLimpiarError()
                                    onResetearDisponibilidad()
                                },
                                label = { Text(loreTexto("Nombre de usuario *", "Username *")) },
                                prefix = { Text("@", color = colores.primario, fontWeight = FontWeight.Bold) },
                                isError = nombreUsuario.isNotBlank() && !usuarioValido,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedButton(
                                onClick = {
                                    errorLocal = null
                                    if (!usuarioValido) alertaFaltantesUsuario = faltantesUsuario
                                    else onVerificarUsuario(usuarioLimpio)
                                },
                                enabled = !authState.verificandoUsuario && nombreUsuario.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(grosorBorde, colores.primario),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                if (authState.verificandoUsuario) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.primario)
                                } else {
                                    Text(loreTexto("Verificar", "Check"), style = MaterialTheme.typography.labelMedium, color = colores.primario)
                                }
                            }
                        }

                        PanelRequisitosUsuario(usuario = usuarioLimpio, faltantes = faltantesUsuario)

                        if (usuarioValido && authState.usuarioDisponible != null) {
                            val disponible = authState.usuarioDisponible == true
                            val colorEstado = if (disponible) colores.exito else colores.error
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = if (disponible) colores.exitoSuave else colores.errorSuave,
                                border = BorderStroke(1.dp, colorEstado.copy(alpha = 0.6f))
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                loreTexto("No disponible: **@$usuarioLimpio**", "Unavailable: **@$usuarioLimpio**")
                                            },
                                            colorDestacado = colorEstado
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoPrincipal
                                    )
                                }
                            }
                        }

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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = contrasena,
                            onValueChange = { contrasena = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Contraseña (mínimo 8 caracteres)", "Password (min. 8 chars)")) },
                            leadingIcon = { Icon(LoreIcons.Contrasena, null, tint = colores.primario) },
                            trailingIcon = {
                                IconButton(onClick = { mostrarPass = !mostrarPass }) {
                                    Icon(if (mostrarPass) LoreIcons.OcultarContrasena else LoreIcons.VerContrasena, null, tint = colores.textoSecundario)
                                }
                            },
                            visualTransformation = if (mostrarPass) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = confirmarContrasena,
                            onValueChange = { confirmarContrasena = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Confirmar contraseña", "Confirm password")) },
                            leadingIcon = { Icon(LoreIcons.Contrasena, null, tint = colores.primario) },
                            trailingIcon = {
                                IconButton(onClick = { mostrarConfirmar = !mostrarConfirmar }) {
                                    Icon(if (mostrarConfirmar) LoreIcons.OcultarContrasena else LoreIcons.VerContrasena, null, tint = colores.textoSecundario)
                                }
                            },
                            visualTransformation = if (mostrarConfirmar) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (errorVisible != null) AvisoErrorFormulario(mensaje = errorVisible)

                        Button(
                            onClick = {
                                when {
                                    !usuarioValido -> alertaFaltantesUsuario = faltantesUsuario
                                    authState.usuarioDisponible == false -> errorLocal = if (esIngles) "Choose an available username." else "Elige un nombre de usuario disponible."
                                    !correoValido -> errorLocal = if (esIngles) "Enter a valid personal email address." else "Ingresa un correo electrónico real y válido."
                                    contrasena.length < 8 -> errorLocal = if (esIngles) "Password must be at least 8 characters." else "La contraseña debe tener al menos 8 caracteres."
                                    contrasena != confirmarContrasena -> errorLocal = if (esIngles) "Passwords do not match." else "Las contraseñas no coinciden."
                                    else -> { errorLocal = null; onLimpiarError(); pasoActual = 2 }
                                }
                            },
                            enabled = !authState.cargando,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                            border = BorderStroke(grosorBorde, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(loreTexto("Siguiente: Tu Perfil", "Next: Your Profile"), style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(LoreIcons.FlechaDerecha, null)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colores.borde)
                            Text(loreTexto("o usa tu cuenta", "or use your account"), style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colores.borde)
                        }

                        OutlinedButton(
                            onClick = {
                                errorLocal = null
                                onLimpiarError()
                                scope.launch {
                                    lanzarInicioConGoogle(context, esIngles, onIniciarConGoogle, onErrorGoogle)
                                }
                            },
                            enabled = !authState.cargando,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(grosorBorde, colores.borde),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = colores.fondo, contentColor = colores.textoPrincipal),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(LoreIcons.Cuenta, null, tint = colores.primario, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(loreTexto("Registrarse con Google", "Sign up with Google"), style = MaterialTheme.typography.labelLarge)
                        }

                        TextButton(onClick = onVolverALogin, modifier = Modifier.fillMaxWidth()) {
                            Text(loreTexto("Ya tengo cuenta, volver al Login", "Already have an account? Back to Login"), style = MaterialTheme.typography.labelLarge, color = colores.primario)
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
                                    modifier = Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape).background(colores.primario),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(LoreIcons.AgregarFoto, loreTexto("Elegir foto", "Pick photo"), tint = colores.sobrePrimario, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(loreTexto("Foto de perfil (opcional)", "Profile photo (optional)"), style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                        }

                        if (esCompletarPerfilGoogle) {
                            OutlinedTextField(
                                value = nombreUsuario,
                                onValueChange = { nombreUsuario = it.replace(" ", ""); errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Nombre de usuario *", "Username *")) },
                                prefix = { Text("@", color = colores.primario, fontWeight = FontWeight.Bold) },
                                isError = nombreUsuario.isNotBlank() && !usuarioValido,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            PanelRequisitosUsuario(usuario = usuarioLimpio, faltantes = faltantesUsuario)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nombre,
                                onValueChange = { nombre = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Nombre *", "First name *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = apellido,
                                onValueChange = { apellido = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Apellido *", "Last name *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = fechaNacimiento,
                                onValueChange = { nueva ->
                                    fechaNacimiento = nueva
                                    CatalogoTiendaGremio.calcularEdadDesdeFecha(nueva)?.let { edadTexto = "$it" }
                                    errorLocal = null; onLimpiarError()
                                },
                                label = { Text(loreTexto("Nacimiento *", "Birth date *")) },
                                placeholder = { Text("dd-mm-aaaa") },
                                trailingIcon = {
                                    IconButton(onClick = { mostrarCalendarioNacimiento = true }) {
                                        Icon(LoreIcons.Cumpleanos, loreTexto("Elegir fecha", "Pick date"), tint = colores.primario)
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1.45f)
                            )

                            OutlinedTextField(
                                value = edadTexto,
                                onValueChange = { edadTexto = it.filter { c -> c.isDigit() }.take(3); errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Edad *", "Age *")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(0.75f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pais,
                                onValueChange = { pais = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("País *", "Country *")) },
                                leadingIcon = { Icon(LoreIcons.Pais, null, tint = colores.primario, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ciudad,
                                onValueChange = { ciudad = it; errorLocal = null; onLimpiarError() },
                                label = { Text(loreTexto("Ciudad *", "City *")) },
                                leadingIcon = { Icon(LoreIcons.Ciudad, null, tint = colores.primario, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = carrera,
                            onValueChange = { carrera = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Carrera *", "Major / Degree *")) },
                            leadingIcon = { Icon(LoreIcons.Asignatura, null, tint = colores.primario) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = institucion,
                            onValueChange = { institucion = it; errorLocal = null; onLimpiarError() },
                            label = { Text(loreTexto("Institución *", "Institution *")) },
                            leadingIcon = { Icon(LoreIcons.Institucion, null, tint = colores.primario) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = loreTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(color = colores.borde)

                        SelectorPrivacidadCompacto(privacidad = privacidad, onCambio = { privacidad = it })

                        if (errorVisible != null) AvisoErrorFormulario(mensaje = errorVisible)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!esCompletarPerfilGoogle) {
                                OutlinedButton(
                                    onClick = { errorLocal = null; pasoActual = 1 },
                                    enabled = !authState.cargando,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(grosorBorde, colores.borde),
                                    modifier = Modifier.weight(0.8f).height(50.dp)
                                ) {
                                    Text(loreTexto("Atrás", "Back"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onCerrarSesionGoogle,
                                    enabled = !authState.cargando,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(grosorBorde, colores.error),
                                    modifier = Modifier.weight(0.8f).height(50.dp)
                                ) {
                                    Text(loreTexto("Salir", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.error)
                                }
                            }

                            Button(
                                onClick = {
                                    if (!usuarioValido) {
                                        alertaFaltantesUsuario = faltantesUsuario
                                        return@Button
                                    }
                                    val edadFinal = edadTexto.toIntOrNull()
                                        ?: CatalogoTiendaGremio.calcularEdadDesdeFecha(fechaNacimiento) ?: 0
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
                                enabled = !authState.cargando,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                                border = BorderStroke(grosorBorde, colores.acentoOro),
                                modifier = Modifier.weight(1.4f).height(50.dp)
                            ) {
                                if (authState.cargando) {
                                    CircularProgressIndicator(color = colores.acentoOro, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                } else {
                                    Text(
                                        text = if (esCompletarPerfilGoogle) loreTexto("Guardar Perfil", "Save Profile")
                                        else loreTexto("Crear Cuenta", "Create Account"),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelRequisitosUsuario(usuario: String, faltantes: List<String>) {
    val colores = LocalLoreColors.current
    if (usuario.isBlank()) {
        Text(
            text = loreTexto(
                "3-20 caracteres: incluye minúscula, mayúscula, número y un signo (${AuthViewModel.SIGNOS_PERMITIDOS}).",
                "3-20 chars: include lowercase, uppercase, number, and a sign (${AuthViewModel.SIGNOS_PERMITIDOS})."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colores.textoSecundario
        )
        return
    }
    if (faltantes.isNotEmpty()) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = colores.errorSuave, border = BorderStroke(1.dp, colores.error)) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(LoreIcons.Advertencia, null, tint = colores.error, modifier = Modifier.size(16.dp))
                    Text(loreTexto("Falta en tu usuario:", "Missing in your username:"), style = MaterialTheme.typography.labelMedium, color = colores.error)
                }
                faltantes.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall, color = colores.error)
                }
            }
        }
    }
}

@Composable
private fun IndicadorPasoRegistro(numero: String, etiqueta: String, activo: Boolean, completado: Boolean, modifier: Modifier = Modifier) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = when { activo -> colores.primario; completado -> colores.exitoSuave; else -> colores.superficie },
        border = BorderStroke(1.dp, when { activo -> colores.acentoOro; completado -> colores.exito; else -> colores.borde })
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(
                text = if (completado) "✓ $etiqueta" else "$numero. $etiqueta",
                style = MaterialTheme.typography.labelMedium,
                color = when { activo -> colores.sobrePrimario; completado -> colores.exito; else -> colores.textoSecundario }
            )
        }
    }
}

@Composable
private fun AvisoErrorFormulario(mensaje: String) {
    val colores = LocalLoreColors.current
    Surface(color = colores.errorSuave, shape = RoundedCornerShape(10.dp), border = BorderStroke(colores.bordeGrosorDp.dp, colores.error), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(LoreIcons.Advertencia, null, tint = colores.error, modifier = Modifier.size(18.dp))
            Text(mensaje, color = colores.error, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Controles de privacidad: el usuario elige exactamente qué pueden ver otros usuarios.
 */
@Composable
internal fun SelectorPrivacidadCompacto(
    privacidad: PrivacidadPerfil,
    onCambio: (PrivacidadPerfil) -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VisibilidadNombre.entries.forEach { opcion ->
                val seleccionada = privacidad.visibilidadNombre == opcion
                FilterChip(
                    selected = seleccionada,
                    onClick = { onCambio(privacidad.copy(visibilidadNombre = opcion)) },
                    label = {
                        Text(loreTexto(opcion.es, opcion.en), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colores.fondo,
                        labelColor = colores.textoPrincipal,
                        selectedContainerColor = colores.primario,
                        selectedLabelColor = colores.sobrePrimario
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = seleccionada,
                        borderColor = colores.borde,
                        selectedBorderColor = colores.acentoOro,
                        borderWidth = grosorBorde,
                        selectedBorderWidth = grosorBorde
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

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