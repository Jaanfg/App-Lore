package com.jaanfg.lore.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.jaanfg.lore.model.DatosPrivadosUsuario
import com.jaanfg.lore.model.DatosRegistroLore
import com.jaanfg.lore.model.PerfilPublicoUsuario
import com.jaanfg.lore.model.PrivacidadPerfil
import com.jaanfg.lore.model.TrofeoPublico
import com.jaanfg.lore.model.VisibilidadNombre
import com.jaanfg.lore.util.AvatarSyncHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class ResumenEstadisticasLocal(
    val nivelActual: Int = 1,
    val xpTotal: Int = 0,
    val tituloHeroe: String = AppViewModel.TITULO_INICIAL_UNIVERSAL,
    val rachaDias: Int = 0,
    val misionesCompletadas: Int = 0,
    val totalMisiones: Int = 0,
    val asignaturas: List<String> = emptyList(),
    val trofeosObtenidos: List<TrofeoPublico> = emptyList()
)

private sealed class ResultadoDisponibilidadUsuario {
    data object Disponible : ResultadoDisponibilidadUsuario()
    data object Ocupado : ResultadoDisponibilidadUsuario()
    data class Error(val mensaje: String) : ResultadoDisponibilidadUsuario()
}

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private var ultimoResumenLocal = ResumenEstadisticasLocal()
    private var resumenInicializado = false
    private var perfilPublicoListener: ListenerRegistration? = null
    private var uidEscuchado: String = ""

    companion object {
        const val SIGNOS_PERMITIDOS = "._!#\$%&*+-?"
        private const val COLECCION_USERNAMES = "usernames"
        private const val COLECCION_PUBLICOS = "usuarios_publicos"
        private const val COLECCION_PRIVADOS = "usuarios_privados"
        private const val COLECCION_USUARIOS = "usuarios"
        private const val COLECCION_HAZANAS = "gremio_hazanas"
        private const val SUBCOLECCION_MISIONES = "misiones"
        private const val SUBCOLECCION_CRONICAS = "cronicas"
        private const val SUBCOLECCION_TABLERO = "tablero"
        private const val PREFS_AVATAR = "lore_avatar_prefs"

        fun limpiarNombreUsuario(entrada: String): String =
            entrada.trim().removePrefix("@").replace(" ", "")

        fun claveUsuario(entrada: String): String =
            limpiarNombreUsuario(entrada).lowercase(Locale.ROOT)

        private fun sanitizarUsuarioSugerido(base: String): String {
            val filtrado = base.trim()
                .removePrefix("@")
                .filter { c ->
                    c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in SIGNOS_PERMITIDOS
                }
                .take(20)
            return if (filtrado.length >= 3 && filtrado.any { it.isLetterOrDigit() }) filtrado else ""
        }

        /**
         * Reglas livianas para el @usuario personalizado:
         * longitud de 3 a 20 caracteres, sin espacios y caracteres válidos.
         */
        fun obtenerFaltantesUsuario(nombreUsuario: String, esIngles: Boolean = false): List<String> {
            val limpio = nombreUsuario.trim().removePrefix("@")
            val faltantes = mutableListOf<String>()

            if (limpio.length !in 3..20) {
                faltantes.add(if (esIngles) "Between 3 and 20 characters" else "Entre 3 y 20 caracteres")
            }
            if (limpio.any { it.isWhitespace() }) {
                faltantes.add(if (esIngles) "No spaces allowed" else "No puede contener espacios")
            }
            val tieneInvalidos = limpio.any { c ->
                c !in 'a'..'z' && c !in 'A'..'Z' && c !in '0'..'9' && c !in SIGNOS_PERMITIDOS && !c.isWhitespace()
            }
            if (tieneInvalidos) {
                faltantes.add(
                    if (esIngles) "Only letters, numbers, and optional signs ($SIGNOS_PERMITIDOS)"
                    else "Solo letras, números y signos opcionales ($SIGNOS_PERMITIDOS)"
                )
            }
            if (limpio.isNotEmpty() && !limpio.any { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }) {
                faltantes.add(
                    if (esIngles) "At least 1 letter or number"
                    else "Al menos 1 letra o número"
                )
            }
            return faltantes
        }

        /**
         * Reglas de seguridad obligatorias para contraseñas nuevas:
         * mínimo 8 caracteres, sin espacios, mayúscula, minúscula, número y signo.
         */
        fun obtenerFaltantesContrasena(contrasena: String, esIngles: Boolean = false): List<String> {
            val faltantes = mutableListOf<String>()

            if (contrasena.length < 8) {
                faltantes.add(if (esIngles) "At least 8 characters" else "Al menos 8 caracteres")
            }
            if (contrasena.any { it.isWhitespace() }) {
                faltantes.add(if (esIngles) "No spaces allowed" else "Sin espacios")
            }
            if (!contrasena.any { it in 'A'..'Z' }) {
                faltantes.add(if (esIngles) "At least 1 uppercase letter (A-Z)" else "Al menos 1 letra mayúscula (A-Z)")
            }
            if (!contrasena.any { it in 'a'..'z' }) {
                faltantes.add(if (esIngles) "At least 1 lowercase letter (a-z)" else "Al menos 1 letra minúscula (a-z)")
            }
            if (!contrasena.any { it in '0'..'9' }) {
                faltantes.add(if (esIngles) "At least 1 number (0-9)" else "Al menos 1 número (0-9)")
            }
            val tieneSigno = contrasena.any { c -> !c.isLetterOrDigit() && !c.isWhitespace() }
            if (!tieneSigno) {
                faltantes.add(if (esIngles) "At least 1 symbol (e.g. ! @ # $ % _ .)" else "Al menos 1 signo (ej. ! @ # $ % _ .)")
            }
            return faltantes
        }
    }

    init {
        verificarSesionActiva()
    }

    override fun onCleared() {
        detenerObservacionPerfilPublico()
        super.onCleared()
    }

    private fun detenerObservacionPerfilPublico() {
        perfilPublicoListener?.remove()
        perfilPublicoListener = null
        uidEscuchado = ""
    }

    private fun iniciarObservacionPerfilPublico(uid: String) {
        if (uid.isBlank() || (uid == uidEscuchado && perfilPublicoListener != null)) return
        detenerObservacionPerfilPublico()
        uidEscuchado = uid
        perfilPublicoListener = firestore.collection(COLECCION_PUBLICOS)
            .document(uid)
            .addSnapshotListener { snapshot, _ ->
                val data = snapshot?.data ?: return@addSnapshotListener
                val amigosActualizados = (data["amigosUids"] as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.distinct()
                    .orEmpty()
                val actuales = _authState.value.perfilPublico.amigosUids
                if (amigosActualizados.toSet() != actuales.toSet()) {
                    _authState.update { state ->
                        state.copy(
                            perfilPublico = state.perfilPublico.copy(amigosUids = amigosActualizados)
                        )
                    }
                    cargarAmigosDesdeFirestore(amigosActualizados)
                }
            }
    }

    private fun requiereVerificacionPara(user: FirebaseUser, proveedor: String): Boolean {
        if (proveedor == "google") return false
        return !user.isEmailVerified
    }

    private fun verificarSesionActiva() {
        val usuarioActual = auth.currentUser
        if (usuarioActual == null) {
            detenerObservacionPerfilPublico()
            _authState.value = AuthUiState(estaAutenticado = false, perfilCargado = true)
            return
        }

        val proveedor = if (usuarioActual.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) "google" else "lore"
        val correo = usuarioActual.email.orEmpty()
        val nombrePorDefecto = usuarioActual.displayName
            ?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
            ?: correo.substringBefore("@").replaceFirstChar { it.titlecase(Locale.getDefault()) }
        val usuarioBase = sanitizarUsuarioSugerido(correo.substringBefore("@"))
        val privadosBase = DatosPrivadosUsuario(nombre = nombrePorDefecto, nombreUsuario = usuarioBase)

        _authState.value = AuthUiState(
            estaAutenticado = true,
            uid = usuarioActual.uid,
            correoUsuario = correo,
            proveedorAuth = proveedor,
            perfilCargado = false,
            requiereVerificarCorreo = requiereVerificacionPara(usuarioActual, proveedor),
            datosPrivados = privadosBase,
            perfilPublico = PerfilPublicoUsuario(
                uid = usuarioActual.uid,
                nombreVisible = privadosBase.calcularNombrePublico(),
                nombreUsuario = usuarioBase,
                fotoUrl = usuarioActual.photoUrl?.toString().orEmpty()
            )
        )

        viewModelScope.launch {
            runCatching { usuarioActual.reload().await() }
            val userFresco = auth.currentUser
            if (userFresco != null) {
                _authState.update {
                    it.copy(requiereVerificarCorreo = requiereVerificacionPara(userFresco, proveedor))
                }
            }
        }

        cargarPerfilDesdeFirestore(usuarioActual.uid, correo, proveedor, esNuevoGoogle = false)
    }

    fun cargarFotoLocalGuardada(context: Context, uid: String) {
        if (uid.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_AVATAR, Context.MODE_PRIVATE)
        val rutaValida = prefs.getString("avatar_$uid", null)?.takeIf { File(it).exists() }
        _authState.update { it.copy(fotoLocalPath = rutaValida) }
    }

    fun limpiarError() = _authState.update { it.copy(mensajeError = null) }
    fun limpiarMensajeInfo() = _authState.update { it.copy(mensajeInfo = null) }
    fun limpiarMensajePerfil() = _authState.update { it.copy(mensajePerfil = null) }
    fun resetearDisponibilidadUsuario() = _authState.update { it.copy(usuarioDisponible = null, verificandoUsuario = false) }
    fun limpiarPerfilAmigoSeleccionado() = _authState.update { it.copy(perfilAmigoSeleccionado = null) }
    fun limpiarBusquedaAmigos() = _authState.update { it.copy(resultadosBusquedaAmigos = emptyList(), buscandoAmigos = false) }

    fun validarFormatoUsuario(nombreUsuario: String): String? {
        val faltantes = obtenerFaltantesUsuario(nombreUsuario, esIngles = false)
        return if (faltantes.isEmpty()) null else "Tu usuario debe cumplir con: ${faltantes.joinToString(", ")}."
    }

    fun validarFormatoContrasena(contrasena: String): String? {
        val faltantes = obtenerFaltantesContrasena(contrasena, esIngles = false)
        return if (faltantes.isEmpty()) null else "Tu contraseña debe cumplir con: ${faltantes.joinToString(", ")}."
    }

    fun verificarDisponibilidadUsuario(nombreUsuario: String) {
        val errorFormato = validarFormatoUsuario(nombreUsuario)
        if (errorFormato != null) {
            _authState.update { it.copy(verificandoUsuario = false, usuarioDisponible = false, mensajeError = errorFormato) }
            return
        }

        val limpio = limpiarNombreUsuario(nombreUsuario)
        val clave = claveUsuario(limpio)
        viewModelScope.launch {
            _authState.update { it.copy(verificandoUsuario = true, usuarioDisponible = null, mensajeError = null) }
            when (val resultado = consultarDisponibilidadEnFirestore(clave)) {
                ResultadoDisponibilidadUsuario.Disponible -> _authState.update {
                    it.copy(
                        verificandoUsuario = false,
                        usuarioDisponible = true,
                        mensajeError = null
                    )
                }
                ResultadoDisponibilidadUsuario.Ocupado -> _authState.update {
                    it.copy(
                        verificandoUsuario = false,
                        usuarioDisponible = false,
                        mensajeError = "El usuario @$limpio ya está en uso. Prueba con otro."
                    )
                }
                is ResultadoDisponibilidadUsuario.Error -> _authState.update {
                    it.copy(
                        verificandoUsuario = false,
                        usuarioDisponible = null,
                        mensajeError = resultado.mensaje
                    )
                }
            }
        }
    }

    private suspend fun consultarDisponibilidadEnFirestore(clave: String): ResultadoDisponibilidadUsuario {
        if (clave.isBlank()) return ResultadoDisponibilidadUsuario.Ocupado
        return try {
            val uidActual = auth.currentUser?.uid
            val docReserva = firestore.collection(COLECCION_USERNAMES).document(clave).get().await()
            if (docReserva.exists()) {
                val dueno = docReserva.getString("uid")
                if (uidActual == null || dueno != uidActual) {
                    return ResultadoDisponibilidadUsuario.Ocupado
                }
            }

            if (uidActual != null) {
                val ocupadoEnPublicos = runCatching {
                    val coincidenciaPublica = firestore.collection(COLECCION_PUBLICOS)
                        .whereEqualTo("nombreUsuarioLower", clave)
                        .limit(2)
                        .get()
                        .await()
                    coincidenciaPublica.documents.any { it.id != uidActual }
                }.getOrDefault(false)

                if (ocupadoEnPublicos) {
                    return ResultadoDisponibilidadUsuario.Ocupado
                }
            }

            ResultadoDisponibilidadUsuario.Disponible
        } catch (e: FirebaseFirestoreException) {
            val mensaje = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firestore bloqueó la consulta de /usernames (PERMISSION_DENIED). Verifica las reglas publicadas."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Sin conexión a internet para verificar disponibilidad."
                else ->
                    "No se pudo verificar disponibilidad (${e.code.name})."
            }
            ResultadoDisponibilidadUsuario.Error(mensaje)
        } catch (e: Exception) {
            ResultadoDisponibilidadUsuario.Error(
                e.localizedMessage ?: "No se pudo verificar disponibilidad. Revisa tu conexión."
            )
        }
    }

    private suspend fun reservarNombreUsuarioEnFirestore(
        uid: String,
        nombreUsuario: String,
        correo: String
    ) {
        val clave = claveUsuario(nombreUsuario)
        require(clave.isNotBlank()) { "Nombre de usuario inválido." }
        firestore.collection(COLECCION_USERNAMES).document(clave).set(
            mapOf(
                "uid" to uid,
                "nombreUsuario" to nombreUsuario,
                "correo" to correo,
                "actualizadoEn" to System.currentTimeMillis()
            )
        ).await()
    }

    private suspend fun liberarNombreUsuarioAnterior(uid: String, nombreUsuarioAnterior: String) {
        val claveAnterior = claveUsuario(nombreUsuarioAnterior)
        if (claveAnterior.isBlank()) return
        runCatching {
            val docRef = firestore.collection(COLECCION_USERNAMES).document(claveAnterior)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("uid") == uid) {
                docRef.delete().await()
            }
        }
    }

    fun iniciarSesion(correoOUsuario: String, contrasena: String) {
        val entradaLimpia = correoOUsuario.trim().removePrefix("@")
        if (entradaLimpia.isEmpty()) {
            _authState.update { it.copy(mensajeError = "Ingresa tu usuario Lore o un correo válido.") }
            return
        }
        if (contrasena.length < 8) {
            _authState.update { it.copy(mensajeError = "La contraseña debe tener al menos 8 caracteres.") }
            return
        }

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }

            val correoFinal = if (entradaLimpia.contains("@")) {
                entradaLimpia
            } else {
                val clave = claveUsuario(entradaLimpia)
                runCatching {
                    firestore.collection(COLECCION_USERNAMES).document(clave).get().await().getString("correo")
                }.getOrNull().orEmpty()
            }

            if (correoFinal.isBlank()) {
                _authState.update {
                    it.copy(cargando = false, mensajeError = "No encontramos una cuenta registrada para @$entradaLimpia.")
                }
                return@launch
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(correoFinal).matches()) {
                _authState.update { it.copy(cargando = false, mensajeError = "Ingresa tu usuario Lore o un correo válido.") }
                return@launch
            }

            try {
                auth.signInWithEmailAndPassword(correoFinal, contrasena).await()
                val user = auth.currentUser
                if (user != null) {
                    runCatching { user.reload().await() }
                }
                val userFresco = auth.currentUser
                val uid = userFresco?.uid.orEmpty()
                val correoReal = userFresco?.email ?: correoFinal
                val faltaVerificar = userFresco != null && requiereVerificacionPara(userFresco, "lore")

                _authState.update {
                    it.copy(
                        estaAutenticado = true,
                        uid = uid,
                        correoUsuario = correoReal,
                        proveedorAuth = "lore",
                        cargando = false,
                        mensajeError = null,
                        mensajeInfo = null,
                        requiereCompletarPerfil = false,
                        requiereVerificarCorreo = faltaVerificar
                    )
                }
                cargarPerfilDesdeFirestore(uid, correoReal, "lore", esNuevoGoogle = false)
            } catch (_: Exception) {
                _authState.update { it.copy(cargando = false, mensajeError = "Credenciales incorrectas o cuenta no registrada.") }
            }
        }
    }

    fun enviarRecuperacionContrasena(correoOUsuario: String) {
        val entradaLimpia = correoOUsuario.trim().removePrefix("@")
        if (entradaLimpia.isEmpty()) {
            _authState.update { it.copy(mensajeError = "Ingresa tu correo electrónico o @usuario para recuperar tu contraseña.") }
            return
        }

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }

            val correoFinal = if (entradaLimpia.contains("@")) {
                entradaLimpia
            } else {
                val clave = claveUsuario(entradaLimpia)
                runCatching {
                    firestore.collection(COLECCION_USERNAMES).document(clave).get().await().getString("correo")
                }.getOrNull().orEmpty()
            }

            if (correoFinal.isBlank()) {
                _authState.update {
                    it.copy(cargando = false, mensajeError = "No encontramos un correo asociado a @$entradaLimpia.")
                }
                return@launch
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(correoFinal).matches()) {
                _authState.update { it.copy(cargando = false, mensajeError = "Ingresa un correo electrónico válido.") }
                return@launch
            }

            try {
                auth.sendPasswordResetEmail(correoFinal).await()
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = null,
                        mensajeInfo = "Enviamos un enlace de recuperación a $correoFinal. Revisa tu bandeja de entrada y spam."
                    )
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = e.localizedMessage ?: "No se pudo enviar el correo de recuperación."
                    )
                }
            }
        }
    }

    fun comprobarVerificacionCorreo() {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }
            try {
                user.reload().await()
                val verificado = auth.currentUser?.isEmailVerified == true
                if (verificado) {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            requiereVerificarCorreo = false,
                            mensajeError = null,
                            mensajeInfo = null
                        )
                    }
                } else {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            mensajeError = "Tu correo aún no aparece verificado. Abre el enlace que llegó a tu bandeja o spam y vuelve a intentarlo."
                        )
                    }
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = e.localizedMessage ?: "No se pudo comprobar la verificación. Revisa tu conexión."
                    )
                }
            }
        }
    }

    fun reenviarCorreoVerificacion() {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }
            try {
                user.sendEmailVerification().await()
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeInfo = "Reenviamos el enlace de verificación a ${user.email.orEmpty()}. Revisa también tu carpeta de spam."
                    )
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = e.localizedMessage ?: "Espera unos minutos antes de reenviar el correo de verificación."
                    )
                }
            }
        }
    }

    fun iniciarSesionConGoogle(idToken: String) {
        if (idToken.isBlank()) {
            _authState.update { it.copy(mensajeError = "No se pudo obtener la credencial de Google.") }
            return
        }

        _authState.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }
        val credencial = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credencial).addOnCompleteListener { tarea ->
            if (tarea.isSuccessful) {
                val user = auth.currentUser
                val uid = user?.uid.orEmpty()
                val correoReal = user?.email.orEmpty()
                val partesNombre = user?.displayName.orEmpty().trim().split(" ").filter { it.isNotBlank() }
                val usuarioSugerido = sanitizarUsuarioSugerido(correoReal.substringBefore("@"))
                val fotoGoogle = user?.photoUrl?.toString().orEmpty()

                val privadosGoogle = DatosPrivadosUsuario(
                    nombre = partesNombre.firstOrNull().orEmpty(),
                    apellido = partesNombre.drop(1).joinToString(" "),
                    nombreUsuario = usuarioSugerido
                )

                _authState.update {
                    it.copy(
                        estaAutenticado = true,
                        uid = uid,
                        correoUsuario = correoReal,
                        proveedorAuth = "google",
                        cargando = false,
                        perfilCargado = false,
                        verificandoUsuario = false,
                        usuarioDisponible = null,
                        mensajeError = null,
                        mensajeInfo = null,
                        requiereVerificarCorreo = false,
                        datosPrivados = privadosGoogle,
                        perfilPublico = it.perfilPublico.copy(
                            uid = uid,
                            nombreVisible = privadosGoogle.calcularNombrePublico(),
                            nombreUsuario = usuarioSugerido,
                            fotoUrl = fotoGoogle
                        )
                    )
                }
                cargarPerfilDesdeFirestore(uid, correoReal, "google", esNuevoGoogle = true)
            } else {
                _authState.update {
                    it.copy(cargando = false, mensajeError = tarea.exception?.localizedMessage ?: "No se pudo iniciar sesión con Google.")
                }
            }
        }
    }

    fun mostrarErrorGoogle(mensaje: String) = _authState.update { it.copy(cargando = false, eliminandoCuenta = false, mensajeError = mensaje) }

    fun registrarCuentaLore(
        context: Context,
        correo: String,
        datos: DatosRegistroLore,
        contrasena: String,
        confirmarContrasena: String,
        fotoUri: Uri?
    ) {
        val correoLimpio = correo.trim()
        validarFormatoUsuario(datos.nombreUsuario)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }
        val usuarioLimpio = limpiarNombreUsuario(datos.nombreUsuario)

        if (correoLimpio.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches()) {
            _authState.update { it.copy(mensajeError = "Ingresa un correo electrónico real y válido.") }
            return
        }
        validarFormatoContrasena(contrasena)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }
        if (contrasena != confirmarContrasena) {
            _authState.update { it.copy(mensajeError = "Las contraseñas no coinciden.") }
            return
        }
        validarCamposPerfil(datos)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }

        val clave = claveUsuario(usuarioLimpio)

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }

            when (val disponibilidad = consultarDisponibilidadEnFirestore(clave)) {
                ResultadoDisponibilidadUsuario.Ocupado -> {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            usuarioDisponible = false,
                            mensajeError = "El usuario @$usuarioLimpio ya existe. Elige otro nombre de usuario."
                        )
                    }
                    return@launch
                }
                is ResultadoDisponibilidadUsuario.Error -> {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            mensajeError = disponibilidad.mensaje
                        )
                    }
                    return@launch
                }
                ResultadoDisponibilidadUsuario.Disponible -> Unit
            }

            var usuarioRecienCreado: FirebaseUser? = null
            try {
                val fotoSincronizada = fotoUri?.let { AvatarSyncHelper.comprimirUriADataUri(context, it) }.orEmpty()

                val user = auth.createUserWithEmailAndPassword(correoLimpio, contrasena).await().user
                    ?: throw IllegalStateException("Usuario no creado")
                usuarioRecienCreado = user
                val uid = user.uid

                val sigueDisponible = consultarDisponibilidadEnFirestore(clave)
                if (sigueDisponible != ResultadoDisponibilidadUsuario.Disponible) {
                    runCatching { user.delete().await() }
                    val msg = if (sigueDisponible is ResultadoDisponibilidadUsuario.Error) {
                        sigueDisponible.mensaje
                    } else {
                        "El usuario @$usuarioLimpio ya está en uso. Elige otro nombre de usuario."
                    }
                    _authState.update {
                        it.copy(
                            cargando = false,
                            usuarioDisponible = if (sigueDisponible is ResultadoDisponibilidadUsuario.Ocupado) false else null,
                            mensajeError = msg
                        )
                    }
                    return@launch
                }

                try {
                    reservarNombreUsuarioEnFirestore(uid, usuarioLimpio, correoLimpio)
                } catch (_: Exception) {
                    runCatching { user.delete().await() }
                    _authState.update {
                        it.copy(
                            cargando = false,
                            usuarioDisponible = false,
                            mensajeError = "El usuario @$usuarioLimpio ya fue tomado por otra persona. Elige otro."
                        )
                    }
                    return@launch
                }

                val privados = DatosPrivadosUsuario(
                    nombre = datos.nombre.trim(),
                    apellido = datos.apellido.trim(),
                    nombreUsuario = usuarioLimpio,
                    fechaNacimiento = datos.fechaNacimiento.trim(),
                    edad = datos.edad,
                    pais = datos.pais.trim(),
                    ciudad = datos.ciudad.trim(),
                    carrera = datos.carrera.trim(),
                    institucion = datos.institucion.trim(),
                    privacidad = datos.privacidad
                )

                runCatching {
                    user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(privados.nombre).build()).await()
                }

                val publico = construirPerfilPublicoFiltrado(
                    uid = uid,
                    privados = privados,
                    fotoUrl = fotoSincronizada,
                    amigosUids = emptyList(),
                    resumen = ultimoResumenLocal,
                    latitudAproximada = null,
                    longitudAproximada = null,
                    ubicacionActualizadaEn = 0L
                )
                guardarPrivadoYPublicoEnFirestore(uid, correoLimpio, "lore", privados, publico)
                iniciarObservacionPerfilPublico(uid)

                val envioVerificacionOk = runCatching { user.sendEmailVerification().await() }.isSuccess

                _authState.value = AuthUiState(
                    estaAutenticado = true,
                    uid = uid,
                    correoUsuario = correoLimpio,
                    proveedorAuth = "lore",
                    cargando = false,
                    perfilCargado = true,
                    requiereCompletarPerfil = false,
                    requiereVerificarCorreo = true,
                    mensajeInfo = if (envioVerificacionOk) {
                        "Enviamos un enlace de verificación a $correoLimpio. Ábrelo y luego pulsa \"Ya verifiqué mi correo\"."
                    } else {
                        "Cuenta creada. Pulsa \"Reenviar correo\" para recibir tu enlace de verificación."
                    },
                    datosPrivados = privados,
                    perfilPublico = publico,
                    fotoLocalPath = null
                )
            } catch (_: FirebaseAuthUserCollisionException) {
                _authState.update {
                    it.copy(cargando = false, mensajeError = "El correo $correoLimpio ya está registrado. Inicia sesión o usa otro correo.")
                }
            } catch (e: Exception) {
                if (usuarioRecienCreado != null && !_authState.value.estaAutenticado) {
                    runCatching { usuarioRecienCreado.delete().await() }
                }
                _authState.update {
                    it.copy(cargando = false, mensajeError = e.localizedMessage ?: "No fue posible registrar la cuenta. Intenta nuevamente.")
                }
            }
        }
    }

    fun completarPerfilGoogle(
        context: Context,
        datos: DatosRegistroLore,
        fotoUri: Uri?
    ) {
        val user = auth.currentUser ?: return
        val uid = user.uid
        validarFormatoUsuario(datos.nombreUsuario)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }
        val usuarioLimpio = limpiarNombreUsuario(datos.nombreUsuario)
        validarCamposPerfil(datos)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }

        val clave = claveUsuario(usuarioLimpio)
        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null) }

            when (val disponibilidad = consultarDisponibilidadEnFirestore(clave)) {
                ResultadoDisponibilidadUsuario.Ocupado -> {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            usuarioDisponible = false,
                            mensajeError = "El usuario @$usuarioLimpio ya está ocupado. Elige otro."
                        )
                    }
                    return@launch
                }
                is ResultadoDisponibilidadUsuario.Error -> {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            mensajeError = disponibilidad.mensaje
                        )
                    }
                    return@launch
                }
                ResultadoDisponibilidadUsuario.Disponible -> Unit
            }

            try {
                try {
                    reservarNombreUsuarioEnFirestore(uid, usuarioLimpio, user.email.orEmpty())
                } catch (e: FirebaseFirestoreException) {
                    val msg = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        "No se pudo reservar @$usuarioLimpio. Puede estar tomado por otra cuenta o faltar permiso de escritura en /usernames."
                    } else {
                        "No se pudo reservar @$usuarioLimpio (${e.code.name}). Intenta de nuevo."
                    }
                    _authState.update {
                        it.copy(
                            cargando = false,
                            usuarioDisponible = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) false else null,
                            mensajeError = msg
                        )
                    }
                    return@launch
                }

                val privados = DatosPrivadosUsuario(
                    nombre = datos.nombre.trim(),
                    apellido = datos.apellido.trim(),
                    nombreUsuario = usuarioLimpio,
                    fechaNacimiento = datos.fechaNacimiento.trim(),
                    edad = datos.edad,
                    pais = datos.pais.trim(),
                    ciudad = datos.ciudad.trim(),
                    carrera = datos.carrera.trim(),
                    institucion = datos.institucion.trim(),
                    privacidad = datos.privacidad
                )

                val fotoGoogle = user.photoUrl?.toString().orEmpty()
                val fotoSincronizada = fotoUri?.let { AvatarSyncHelper.comprimirUriADataUri(context, it) } ?: fotoGoogle
                val actualPub = _authState.value.perfilPublico

                val publico = construirPerfilPublicoFiltrado(
                    uid = uid,
                    privados = privados,
                    fotoUrl = fotoSincronizada,
                    amigosUids = actualPub.amigosUids,
                    resumen = ultimoResumenLocal,
                    latitudAproximada = actualPub.latitudAproximada,
                    longitudAproximada = actualPub.longitudAproximada,
                    ubicacionActualizadaEn = actualPub.ubicacionActualizadaEn
                )
                guardarPrivadoYPublicoEnFirestore(uid, user.email.orEmpty(), "google", privados, publico)
                eliminarFotoLocalInterna(context, uid)
                iniciarObservacionPerfilPublico(uid)

                _authState.update {
                    it.copy(
                        cargando = false,
                        perfilCargado = true,
                        requiereCompletarPerfil = false,
                        datosPrivados = privados,
                        perfilPublico = publico,
                        fotoLocalPath = null,
                        mensajeError = null
                    )
                }
            } catch (e: Exception) {
                _authState.update { it.copy(cargando = false, mensajeError = e.localizedMessage ?: "No se pudo guardar tu perfil.") }
            }
        }
    }

    /**
     * Cambia únicamente el @usuario de forma atómica con WriteBatch,
     * sin modificar el nombre real ni los datos personales del usuario.
     */
    fun cambiarNombreUsuario(nuevoUsuarioRaw: String) {
        val estadoActual = _authState.value
        val uid = estadoActual.uid
        if (uid.isBlank() || estadoActual.cargando) return

        validarFormatoUsuario(nuevoUsuarioRaw)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }

        val usuarioAnterior = estadoActual.datosPrivados.nombreUsuario
        val usuarioNuevo = limpiarNombreUsuario(nuevoUsuarioRaw)
        val claveAnterior = claveUsuario(usuarioAnterior)
        val claveNueva = claveUsuario(usuarioNuevo)

        if (usuarioNuevo == usuarioAnterior) {
            _authState.update {
                it.copy(
                    mensajeError = null,
                    mensajePerfil = "Ya estás usando el usuario @$usuarioNuevo."
                )
            }
            return
        }

        viewModelScope.launch {
            _authState.update {
                it.copy(
                    cargando = true,
                    mensajeError = null,
                    mensajePerfil = null
                )
            }
            try {
                if (claveNueva != claveAnterior) {
                    when (val disponibilidad = consultarDisponibilidadEnFirestore(claveNueva)) {
                        ResultadoDisponibilidadUsuario.Ocupado -> {
                            _authState.update {
                                it.copy(
                                    cargando = false,
                                    usuarioDisponible = false,
                                    mensajeError = "El usuario @$usuarioNuevo ya está en uso. Prueba con otro."
                                )
                            }
                            return@launch
                        }
                        is ResultadoDisponibilidadUsuario.Error -> {
                            _authState.update {
                                it.copy(
                                    cargando = false,
                                    mensajeError = disponibilidad.mensaje
                                )
                            }
                            return@launch
                        }
                        ResultadoDisponibilidadUsuario.Disponible -> Unit
                    }
                }

                val privadosActualizados = estadoActual.datosPrivados.copy(nombreUsuario = usuarioNuevo)
                val actualPub = estadoActual.perfilPublico
                val publicoActualizado = construirPerfilPublicoFiltrado(
                    uid = uid,
                    privados = privadosActualizados,
                    fotoUrl = actualPub.fotoUrl,
                    amigosUids = actualPub.amigosUids,
                    resumen = ultimoResumenLocal,
                    latitudAproximada = actualPub.latitudAproximada,
                    longitudAproximada = actualPub.longitudAproximada,
                    ubicacionActualizadaEn = actualPub.ubicacionActualizadaEn
                )

                val borrarReservaAnterior = if (claveAnterior.isNotBlank() && claveAnterior != claveNueva) {
                    runCatching {
                        val snapAnt = firestore.collection(COLECCION_USERNAMES).document(claveAnterior).get().await()
                        snapAnt.exists() && snapAnt.getString("uid") == uid
                    }.getOrDefault(false)
                } else {
                    false
                }

                val ahora = System.currentTimeMillis()
                val batch = firestore.batch()
                val refNuevaReserva = firestore.collection(COLECCION_USERNAMES).document(claveNueva)
                val refPrivado = firestore.collection(COLECCION_PRIVADOS).document(uid)
                val refPublico = firestore.collection(COLECCION_PUBLICOS).document(uid)

                batch.set(
                    refNuevaReserva,
                    mapOf(
                        "uid" to uid,
                        "nombreUsuario" to usuarioNuevo,
                        "correo" to estadoActual.correoUsuario,
                        "actualizadoEn" to ahora
                    )
                )
                batch.set(
                    refPrivado,
                    mapOf(
                        "nombreUsuario" to usuarioNuevo,
                        "ultimaActualizacion" to ahora
                    ),
                    SetOptions.merge()
                )
                batch.set(
                    refPublico,
                    mapOf(
                        "nombreUsuario" to usuarioNuevo,
                        "nombreUsuarioLower" to claveNueva,
                        "nombreVisible" to publicoActualizado.nombreVisible,
                        "nombreVisibleLower" to publicoActualizado.nombreVisible.lowercase(Locale.ROOT)
                    ),
                    SetOptions.merge()
                )
                if (borrarReservaAnterior) {
                    batch.delete(firestore.collection(COLECCION_USERNAMES).document(claveAnterior))
                }
                batch.commit().await()

                sincronizarAutorEnHazanas(uid, publicoActualizado.etiquetaPrincipal, publicoActualizado.fotoUrl)

                _authState.update {
                    it.copy(
                        cargando = false,
                        verificandoUsuario = false,
                        usuarioDisponible = null,
                        datosPrivados = privadosActualizados,
                        perfilPublico = publicoActualizado,
                        mensajePerfil = "Tu @usuario se actualizó a @$usuarioNuevo."
                    )
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = e.localizedMessage ?: "No se pudo cambiar tu nombre de usuario."
                    )
                }
            }
        }
    }

    fun actualizarPerfilExistente(
        context: Context,
        datos: DatosRegistroLore,
        nuevaFotoUri: Uri?,
        eliminarFoto: Boolean = false
    ) {
        val uid = _authState.value.uid
        if (uid.isBlank()) return
        validarCamposPerfil(datos)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }

        val estadoActual = _authState.value
        val usuarioAnterior = estadoActual.datosPrivados.nombreUsuario
        val entradaUsuario = datos.nombreUsuario.ifBlank { usuarioAnterior }
        val usuarioFinal = limpiarNombreUsuario(entradaUsuario)
        val cambioUsuario = claveUsuario(usuarioFinal) != claveUsuario(usuarioAnterior)

        if (cambioUsuario) {
            validarFormatoUsuario(entradaUsuario)?.let { err ->
                _authState.update { it.copy(mensajeError = err) }
                return
            }
        }

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajePerfil = null) }
            try {
                if (cambioUsuario) {
                    val claveNueva = claveUsuario(usuarioFinal)
                    when (val disponibilidad = consultarDisponibilidadEnFirestore(claveNueva)) {
                        ResultadoDisponibilidadUsuario.Ocupado -> {
                            _authState.update {
                                it.copy(
                                    cargando = false,
                                    usuarioDisponible = false,
                                    mensajeError = "El usuario @$usuarioFinal ya está en uso. Elige otro."
                                )
                            }
                            return@launch
                        }
                        is ResultadoDisponibilidadUsuario.Error -> {
                            _authState.update {
                                it.copy(
                                    cargando = false,
                                    mensajeError = disponibilidad.mensaje
                                )
                            }
                            return@launch
                        }
                        ResultadoDisponibilidadUsuario.Disponible -> Unit
                    }
                    reservarNombreUsuarioEnFirestore(uid, usuarioFinal, estadoActual.correoUsuario)
                }

                val cambioFoto = eliminarFoto || nuevaFotoUri != null
                val fotoSincronizada = when {
                    eliminarFoto -> ""
                    nuevaFotoUri != null -> AvatarSyncHelper.comprimirUriADataUri(context, nuevaFotoUri)
                        ?: throw IllegalStateException("No se pudo procesar la imagen elegida.")
                    else -> estadoActual.perfilPublico.fotoUrl
                }

                val privados = DatosPrivadosUsuario(
                    nombre = datos.nombre.trim(),
                    apellido = datos.apellido.trim(),
                    nombreUsuario = usuarioFinal,
                    fechaNacimiento = datos.fechaNacimiento.trim(),
                    edad = datos.edad,
                    pais = datos.pais.trim(),
                    ciudad = datos.ciudad.trim(),
                    carrera = datos.carrera.trim(),
                    institucion = datos.institucion.trim(),
                    privacidad = datos.privacidad
                )

                val actualPub = estadoActual.perfilPublico
                val publico = construirPerfilPublicoFiltrado(
                    uid = uid,
                    privados = privados,
                    fotoUrl = fotoSincronizada,
                    amigosUids = actualPub.amigosUids,
                    resumen = ultimoResumenLocal,
                    latitudAproximada = actualPub.latitudAproximada,
                    longitudAproximada = actualPub.longitudAproximada,
                    ubicacionActualizadaEn = actualPub.ubicacionActualizadaEn
                )
                guardarPrivadoYPublicoEnFirestore(uid, estadoActual.correoUsuario, estadoActual.proveedorAuth, privados, publico)

                if (cambioUsuario) {
                    liberarNombreUsuarioAnterior(uid, usuarioAnterior)
                }

                if (cambioFoto) {
                    eliminarFotoLocalInterna(context, uid)
                }
                sincronizarAutorEnHazanas(uid, publico.etiquetaPrincipal, fotoSincronizada)

                _authState.update {
                    it.copy(
                        cargando = false,
                        datosPrivados = privados,
                        perfilPublico = publico,
                        fotoLocalPath = if (cambioFoto) null else it.fotoLocalPath,
                        mensajePerfil = "Perfil actualizado."
                    )
                }
            } catch (e: Exception) {
                _authState.update { it.copy(cargando = false, mensajeError = e.localizedMessage ?: "Error al actualizar perfil.") }
            }
        }
    }

    fun actualizarPrivacidad(nuevaPrivacidad: PrivacidadPerfil) {
        val estadoActual = _authState.value
        val uid = estadoActual.uid
        if (uid.isBlank()) return

        val privadosActualizados = estadoActual.datosPrivados.copy(privacidad = nuevaPrivacidad)
        val actualPub = estadoActual.perfilPublico
        val publicoActualizado = construirPerfilPublicoFiltrado(
            uid = uid,
            privados = privadosActualizados,
            fotoUrl = actualPub.fotoUrl,
            amigosUids = actualPub.amigosUids,
            resumen = ultimoResumenLocal,
            latitudAproximada = actualPub.latitudAproximada,
            longitudAproximada = actualPub.longitudAproximada,
            ubicacionActualizadaEn = actualPub.ubicacionActualizadaEn
        )

        _authState.update {
            it.copy(
                datosPrivados = privadosActualizados,
                perfilPublico = publicoActualizado,
                mensajeError = null
            )
        }

        viewModelScope.launch {
            runCatching {
                guardarPrivadoYPublicoEnFirestore(uid, estadoActual.correoUsuario, estadoActual.proveedorAuth, privadosActualizados, publicoActualizado)
                sincronizarAutorEnHazanas(uid, publicoActualizado.etiquetaPrincipal, publicoActualizado.fotoUrl)
            }.onFailure { err ->
                _authState.update {
                    it.copy(mensajeError = err.localizedMessage ?: "No se pudo guardar tu configuración de privacidad.")
                }
            }
        }
    }

    fun actualizarUbicacionAproximada(latitudAproximada: Double, longitudAproximada: Double) {
        val estadoActual = _authState.value
        val uid = estadoActual.uid
        if (uid.isBlank() || !estadoActual.datosPrivados.privacidad.compartirProximidadCampus) return

        val ahora = System.currentTimeMillis()
        _authState.update { state ->
            state.copy(
                perfilPublico = state.perfilPublico.copy(
                    latitudAproximada = latitudAproximada,
                    longitudAproximada = longitudAproximada,
                    ubicacionActualizadaEn = ahora
                )
            )
        }

        viewModelScope.launch {
            runCatching {
                firestore.collection(COLECCION_PUBLICOS)
                    .document(uid)
                    .set(
                        mapOf(
                            "latitudAproximada" to latitudAproximada,
                            "longitudAproximada" to longitudAproximada,
                            "ubicacionActualizadaEn" to ahora
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }
        }
    }

    fun actualizarFotoPerfil(
        context: Context,
        nuevaFotoUri: Uri?,
        eliminarFoto: Boolean = false
    ) {
        val uid = _authState.value.uid
        if (uid.isBlank()) return

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajePerfil = null) }
            try {
                val fotoSincronizada = when {
                    eliminarFoto -> ""
                    nuevaFotoUri != null -> AvatarSyncHelper.comprimirUriADataUri(context, nuevaFotoUri)
                        ?: throw IllegalStateException("No se pudo procesar la imagen elegida.")
                    else -> {
                        _authState.update { it.copy(cargando = false) }
                        return@launch
                    }
                }

                firestore.collection(COLECCION_PUBLICOS)
                    .document(uid)
                    .set(mapOf("fotoUrl" to fotoSincronizada), SetOptions.merge())
                    .await()

                eliminarFotoLocalInterna(context, uid)
                val etiquetaAutor = _authState.value.perfilPublico.etiquetaPrincipal
                sincronizarAutorEnHazanas(uid, etiquetaAutor, fotoSincronizada)

                _authState.update { state ->
                    state.copy(
                        cargando = false,
                        fotoLocalPath = null,
                        perfilPublico = state.perfilPublico.copy(fotoUrl = fotoSincronizada),
                        mensajePerfil = if (eliminarFoto) {
                            "Foto de perfil eliminada."
                        } else {
                            "Foto de perfil actualizada."
                        }
                    )
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = e.localizedMessage ?: "No se pudo actualizar la foto de perfil."
                    )
                }
            }
        }
    }

    private suspend fun sincronizarAutorEnHazanas(uid: String, nombreVisible: String, fotoUrl: String) {
        if (uid.isBlank()) return
        runCatching {
            val snap = firestore.collection(COLECCION_HAZANAS)
                .whereEqualTo("autorUid", uid)
                .get()
                .await()
            val cambios = mapOf(
                "autorFotoUrl" to fotoUrl,
                "autorNombre" to nombreVisible
            )
            snap.documents.forEach { doc ->
                runCatching { doc.reference.update(cambios).await() }
            }
        }
    }

    fun eliminarCuenta(
        context: Context,
        contrasena: String? = null,
        googleIdToken: String? = null,
        onLimpiarDatosLocales: suspend (String) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            _authState.update { it.copy(mensajeError = "No hay una sesión activa para eliminar.") }
            return
        }

        val uid = user.uid
        val estadoActual = _authState.value
        val proveedor = estadoActual.proveedorAuth
        val correo = user.email.orEmpty().ifBlank { estadoActual.correoUsuario }
        val nombreUsuarioActual = estadoActual.datosPrivados.nombreUsuario

        if (proveedor == "google" && googleIdToken.isNullOrBlank()) {
            _authState.update { it.copy(mensajeError = "Confirma nuevamente con tu cuenta de Google para continuar.") }
            return
        }
        if (proveedor != "google" && contrasena.isNullOrBlank()) {
            _authState.update { it.copy(mensajeError = "Ingresa tu contraseña actual para confirmar la eliminación.") }
            return
        }

        viewModelScope.launch {
            _authState.update { it.copy(eliminandoCuenta = true, mensajeError = null, mensajePerfil = null) }

            try {
                val credencial = if (proveedor == "google") {
                    GoogleAuthProvider.getCredential(googleIdToken!!, null)
                } else {
                    EmailAuthProvider.getCredential(correo, contrasena!!)
                }
                user.reauthenticate(credencial).await()

                detenerObservacionPerfilPublico()
                limpiarDatosNubeUsuario(uid = uid, nombreUsuario = nombreUsuarioActual)

                runCatching { onLimpiarDatosLocales(uid) }
                eliminarFotoLocalInterna(context, uid)

                user.delete().await()

                resumenInicializado = false
                ultimoResumenLocal = ResumenEstadisticasLocal()
                _authState.value = AuthUiState(
                    estaAutenticado = false,
                    perfilCargado = true,
                    mensajeInfo = "Tu cuenta y todos tus datos de Lore fueron eliminados permanentemente."
                )
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                _authState.update {
                    it.copy(
                        eliminandoCuenta = false,
                        mensajeError = "La contraseña ingresada es incorrecta."
                    )
                }
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                _authState.update {
                    it.copy(
                        eliminandoCuenta = false,
                        mensajeError = "Por seguridad, cierra sesión, vuelve a ingresar e intenta eliminar tu cuenta nuevamente."
                    )
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(
                        eliminandoCuenta = false,
                        mensajeError = e.localizedMessage ?: "No se pudo eliminar la cuenta. Intenta nuevamente."
                    )
                }
            }
        }
    }

    private suspend fun limpiarDatosNubeUsuario(uid: String, nombreUsuario: String) {
        runCatching {
            val misionesSnap = firestore.collection(COLECCION_PRIVADOS)
                .document(uid)
                .collection(SUBCOLECCION_MISIONES)
                .get()
                .await()
            misionesSnap.documents.forEach { doc ->
                runCatching { doc.reference.delete().await() }
            }
        }

        runCatching {
            firestore.collection(COLECCION_PRIVADOS).document(uid).delete().await()
        }

        runCatching {
            firestore.collection(COLECCION_PUBLICOS).document(uid).delete().await()
        }

        if (nombreUsuario.isNotBlank()) {
            liberarNombreUsuarioAnterior(uid, nombreUsuario)
        }

        runCatching {
            firestore.collection(COLECCION_USUARIOS)
                .document(uid)
                .collection(SUBCOLECCION_TABLERO)
                .document("estado")
                .delete()
                .await()
        }

        runCatching {
            val cronicasSnap = firestore.collection(COLECCION_USUARIOS)
                .document(uid)
                .collection(SUBCOLECCION_CRONICAS)
                .get()
                .await()
            cronicasSnap.documents.forEach { doc ->
                runCatching { doc.reference.delete().await() }
            }
        }

        runCatching {
            firestore.collection(COLECCION_USUARIOS).document(uid).delete().await()
        }

        runCatching {
            val hazanasSnap = firestore.collection(COLECCION_HAZANAS)
                .whereEqualTo("autorUid", uid)
                .get()
                .await()
            hazanasSnap.documents.forEach { doc ->
                runCatching { doc.reference.delete().await() }
            }
        }
    }

    private suspend fun eliminarFotoLocalInterna(context: Context, uid: String) = withContext(Dispatchers.IO) {
        runCatching {
            val carpeta = File(context.filesDir, "avatares")
            carpeta.listFiles()?.filter { it.name.startsWith("avatar_${uid}_") }?.forEach { it.delete() }
            context.getSharedPreferences(PREFS_AVATAR, Context.MODE_PRIVATE)
                .edit()
                .remove("avatar_$uid")
                .apply()
        }
    }

    fun sincronizarResumenPublico(
        nivelActual: Int,
        xpTotal: Int,
        tituloHeroe: String,
        rachaDias: Int,
        misionesCompletadas: Int,
        totalMisiones: Int,
        asignaturas: List<String>,
        trofeosObtenidos: List<TrofeoPublico>
    ) {
        val asignaturasLimpias = asignaturas.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase(Locale.ROOT) }.take(15)
        val nuevoResumen = ResumenEstadisticasLocal(
            nivelActual, xpTotal, tituloHeroe, rachaDias, misionesCompletadas, totalMisiones, asignaturasLimpias, trofeosObtenidos
        )

        val cambioResumen = !resumenInicializado || ultimoResumenLocal != nuevoResumen
        ultimoResumenLocal = nuevoResumen
        resumenInicializado = true

        val estadoActual = _authState.value
        val uid = estadoActual.uid
        if (uid.isBlank() || !estadoActual.perfilCargado || estadoActual.requiereCompletarPerfil || estadoActual.requiereVerificarCorreo || !cambioResumen) return

        val actualPub = estadoActual.perfilPublico
        val publicoFiltrado = construirPerfilPublicoFiltrado(
            uid = uid,
            privados = estadoActual.datosPrivados,
            fotoUrl = actualPub.fotoUrl,
            amigosUids = actualPub.amigosUids,
            resumen = nuevoResumen,
            latitudAproximada = actualPub.latitudAproximada,
            longitudAproximada = actualPub.longitudAproximada,
            ubicacionActualizadaEn = actualPub.ubicacionActualizadaEn
        )
        if (publicoFiltrado == estadoActual.perfilPublico) return

        _authState.update { it.copy(perfilPublico = publicoFiltrado) }
        viewModelScope.launch { runCatching { escribirDocumentoPublico(uid, publicoFiltrado) } }
    }

    fun sincronizarInventarioPrivado(monedas: Int, llaves: Int, escudosRacha: Int) {
        val uid = _authState.value.uid
        if (uid.isBlank() || !_authState.value.perfilCargado || _authState.value.requiereVerificarCorreo) return
        viewModelScope.launch {
            runCatching {
                firestore.collection(COLECCION_PRIVADOS).document(uid).set(
                    mapOf("monedas" to monedas, "llaves" to llaves, "escudosRacha" to escudosRacha, "ultimaActualizacion" to System.currentTimeMillis()),
                    SetOptions.merge()
                ).await()
            }
        }
    }

    fun buscarUsuariosParaAmistad(consulta: String) {
        val termino = consulta.trim().lowercase(Locale.ROOT).removePrefix("@")
        val uidPropio = _authState.value.uid
        if (termino.length < 2 || uidPropio.isBlank()) {
            _authState.update { it.copy(resultadosBusquedaAmigos = emptyList(), buscandoAmigos = false) }
            return
        }

        viewModelScope.launch {
            _authState.update { it.copy(buscandoAmigos = true, mensajeError = null) }
            try {
                val snapshot = firestore.collection(COLECCION_PUBLICOS).limit(60).get().await()
                val coincidencias = snapshot.documents
                    .mapNotNull { mapearDocumentoAPerfilPublico(it.id, it.data) }
                    .filter { perfil ->
                        perfil.uid != uidPropio && (
                                perfil.nombreUsuario.lowercase(Locale.ROOT).contains(termino) ||
                                        perfil.nombreVisible.lowercase(Locale.ROOT).contains(termino) ||
                                        (perfil.institucion.isNotBlank() && perfil.institucion.lowercase(Locale.ROOT).contains(termino))
                                )
                    }
                    .take(15)
                _authState.update { it.copy(resultadosBusquedaAmigos = coincidencias, buscandoAmigos = false) }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(buscandoAmigos = false, mensajeError = "No se pudo buscar amigos: ${e.localizedMessage ?: "revisa tu conexión"}")
                }
            }
        }
    }

    fun eliminarAmigo(uidAmigo: String) {
        val uidPropio = _authState.value.uid
        if (uidPropio.isBlank() || uidAmigo.isBlank()) return
        viewModelScope.launch {
            try {
                val batch = firestore.batch()
                val refPropio = firestore.collection(COLECCION_PUBLICOS).document(uidPropio)
                val refAmigo = firestore.collection(COLECCION_PUBLICOS).document(uidAmigo)
                batch.update(refPropio, "amigosUids", FieldValue.arrayRemove(uidAmigo))
                batch.update(refAmigo, "amigosUids", FieldValue.arrayRemove(uidPropio))
                batch.commit().await()

                _authState.update { state ->
                    state.copy(
                        perfilPublico = state.perfilPublico.copy(amigosUids = state.perfilPublico.amigosUids.filterNot { it == uidAmigo }),
                        amigos = state.amigos.filterNot { it.uid == uidAmigo },
                        perfilAmigoSeleccionado = state.perfilAmigoSeleccionado?.takeIf { it.uid != uidAmigo },
                        mensajePerfil = "Amigo eliminado de tu lista."
                    )
                }
            } catch (_: Exception) {
                _authState.update { it.copy(mensajeError = "No se pudo eliminar al amigo.") }
            }
        }
    }

    fun abrirPerfilAmigo(uidAmigo: String) {
        val enCache = _authState.value.amigos.find { it.uid == uidAmigo }
            ?: _authState.value.resultadosBusquedaAmigos.find { it.uid == uidAmigo }
        if (enCache != null) _authState.update { it.copy(perfilAmigoSeleccionado = enCache) }

        viewModelScope.launch {
            runCatching {
                val doc = firestore.collection(COLECCION_PUBLICOS).document(uidAmigo).get().await()
                mapearDocumentoAPerfilPublico(doc.id, doc.data)?.let { perfilFresco ->
                    _authState.update { it.copy(perfilAmigoSeleccionado = perfilFresco) }
                }
            }
        }
    }

    fun cerrarSesion() {
        detenerObservacionPerfilPublico()
        auth.signOut()
        resumenInicializado = false
        ultimoResumenLocal = ResumenEstadisticasLocal()
        _authState.value = AuthUiState(estaAutenticado = false, perfilCargado = true)
    }

    private fun cargarPerfilDesdeFirestore(uid: String, correo: String, proveedor: String, esNuevoGoogle: Boolean) {
        if (uid.isBlank()) return
        viewModelScope.launch {
            try {
                val docPublico = firestore.collection(COLECCION_PUBLICOS).document(uid).get().await()
                val docPrivado = runCatching { firestore.collection(COLECCION_PRIVADOS).document(uid).get().await() }.getOrNull()

                if (docPublico.exists() || docPrivado?.exists() == true) {
                    val perfilPubBase = mapearDocumentoAPerfilPublico(uid, docPublico.data) ?: _authState.value.perfilPublico
                    val privados = mapearDocumentoAPrivados(docPrivado?.data, perfilPubBase, correo)
                    val nombrePublicoCalculado = privados.calcularNombrePublico()
                    val perfilPub = perfilPubBase.copy(
                        nombreVisible = nombrePublicoCalculado.ifBlank { perfilPubBase.nombreVisible },
                        nombreUsuario = privados.nombreUsuario.ifBlank { perfilPubBase.nombreUsuario }
                    )
                    val perfilIncompletoGoogle = esNuevoGoogle &&
                            (privados.institucion.isBlank() || privados.carrera.isBlank() || privados.ciudad.isBlank())

                    _authState.update {
                        it.copy(
                            datosPrivados = privados,
                            perfilPublico = perfilPub,
                            perfilCargado = true,
                            requiereCompletarPerfil = perfilIncompletoGoogle
                        )
                    }
                    cargarAmigosDesdeFirestore(perfilPub.amigosUids)
                    iniciarObservacionPerfilPublico(uid)
                } else {
                    val nombreBase = _authState.value.datosPrivados.nombre
                        .ifBlank { correo.substringBefore("@").replaceFirstChar { it.titlecase(Locale.getDefault()) } }
                    val usuarioBase = sanitizarUsuarioSugerido(correo.substringBefore("@"))
                    val privadosBase = _authState.value.datosPrivados.copy(nombre = nombreBase, nombreUsuario = usuarioBase)

                    _authState.update {
                        it.copy(
                            datosPrivados = privadosBase,
                            perfilPublico = it.perfilPublico.copy(
                                uid = uid,
                                nombreVisible = privadosBase.calcularNombrePublico(),
                                nombreUsuario = usuarioBase
                            ),
                            perfilCargado = true,
                            requiereCompletarPerfil = esNuevoGoogle || proveedor == "google"
                        )
                    }
                }
            } catch (_: Exception) {
                _authState.update { it.copy(perfilCargado = true, requiereCompletarPerfil = esNuevoGoogle) }
            }
        }
    }

    private fun cargarAmigosDesdeFirestore(amigosUids: List<String>) {
        if (amigosUids.isEmpty()) {
            _authState.update { it.copy(amigos = emptyList()) }
            return
        }
        viewModelScope.launch {
            val lista = mutableListOf<PerfilPublicoUsuario>()
            amigosUids.distinct().take(30).forEach { amigoUid ->
                runCatching {
                    val doc = firestore.collection(COLECCION_PUBLICOS).document(amigoUid).get().await()
                    mapearDocumentoAPerfilPublico(doc.id, doc.data)?.let { lista.add(it) }
                }
            }
            _authState.update {
                it.copy(amigos = lista.sortedBy { amigo -> amigo.etiquetaPrincipal.lowercase(Locale.ROOT) })
            }
        }
    }

    private fun construirPerfilPublicoFiltrado(
        uid: String,
        privados: DatosPrivadosUsuario,
        fotoUrl: String,
        amigosUids: List<String>,
        resumen: ResumenEstadisticasLocal,
        latitudAproximada: Double?,
        longitudAproximada: Double?,
        ubicacionActualizadaEn: Long
    ): PerfilPublicoUsuario {
        val p = privados.privacidad
        return PerfilPublicoUsuario(
            uid = uid,
            nombreVisible = privados.calcularNombrePublico(),
            nombreUsuario = privados.nombreUsuario,
            fotoUrl = fotoUrl,
            edadVisible = if (p.mostrarEdad && privados.edad > 0) privados.edad else null,
            pais = if (p.mostrarPais) privados.pais else "",
            ciudad = if (p.mostrarCiudad) privados.ciudad else "",
            carrera = if (p.mostrarCarrera) privados.carrera else "",
            institucion = if (p.mostrarInstitucion) privados.institucion else "",
            mostrarEstadisticas = p.mostrarEstadisticas,
            nivelActual = if (p.mostrarEstadisticas) resumen.nivelActual else 0,
            xpTotal = if (p.mostrarEstadisticas) resumen.xpTotal else 0,
            tituloHeroe = if (p.mostrarEstadisticas) resumen.tituloHeroe else "",
            rachaDias = if (p.mostrarEstadisticas) resumen.rachaDias else 0,
            misionesCompletadas = if (p.mostrarEstadisticas) resumen.misionesCompletadas else 0,
            totalMisiones = if (p.mostrarEstadisticas) resumen.totalMisiones else 0,
            asignaturas = if (p.mostrarAsignaturas) resumen.asignaturas else emptyList(),
            trofeosObtenidos = if (p.mostrarTrofeos) resumen.trofeosObtenidos else emptyList(),
            amigosUids = amigosUids,
            latitudAproximada = if (p.compartirProximidadCampus) latitudAproximada else null,
            longitudAproximada = if (p.compartirProximidadCampus) longitudAproximada else null,
            ubicacionActualizadaEn = if (p.compartirProximidadCampus) ubicacionActualizadaEn else 0L
        )
    }

    private suspend fun guardarPrivadoYPublicoEnFirestore(
        uid: String,
        correo: String,
        proveedor: String,
        privados: DatosPrivadosUsuario,
        publico: PerfilPublicoUsuario
    ) {
        val p = privados.privacidad
        val datosPrivadosMap = mapOf(
            "uid" to uid,
            "correo" to correo,
            "proveedorAuth" to proveedor,
            "nombre" to privados.nombre,
            "apellido" to privados.apellido,
            "nombreUsuario" to privados.nombreUsuario,
            "fechaNacimiento" to privados.fechaNacimiento,
            "edad" to privados.edad,
            "pais" to privados.pais,
            "ciudad" to privados.ciudad,
            "carrera" to privados.carrera,
            "institucion" to privados.institucion,
            "privacidad" to mapOf(
                "visibilidadNombre" to p.visibilidadNombre.clave,
                "mostrarEdad" to p.mostrarEdad,
                "mostrarPais" to p.mostrarPais,
                "mostrarCiudad" to p.mostrarCiudad,
                "mostrarInstitucion" to p.mostrarInstitucion,
                "mostrarCarrera" to p.mostrarCarrera,
                "mostrarAsignaturas" to p.mostrarAsignaturas,
                "mostrarEstadisticas" to p.mostrarEstadisticas,
                "mostrarTrofeos" to p.mostrarTrofeos,
                "compartirProximidadCampus" to p.compartirProximidadCampus
            ),
            "ultimaActualizacion" to System.currentTimeMillis()
        )
        firestore.collection(COLECCION_PRIVADOS).document(uid).set(datosPrivadosMap, SetOptions.merge()).await()
        escribirDocumentoPublico(uid, publico)

        if (privados.nombreUsuario.isNotBlank()) {
            runCatching {
                reservarNombreUsuarioEnFirestore(uid, privados.nombreUsuario, correo)
            }
        }
    }

    private suspend fun escribirDocumentoPublico(uid: String, publico: PerfilPublicoUsuario) {
        val trofeosMap = publico.trofeosObtenidos.map { mapOf("id" to it.id, "titulo" to it.titulo, "rango" to it.rango) }
        val tieneProximidad = publico.latitudAproximada != null &&
                publico.longitudAproximada != null &&
                publico.ubicacionActualizadaEn > 0L

        val datosPublicosMap = hashMapOf<String, Any?>(
            "uid" to uid,
            "nombreVisible" to publico.nombreVisible,
            "nombreVisibleLower" to publico.nombreVisible.lowercase(Locale.ROOT),
            "nombreUsuario" to publico.nombreUsuario,
            "nombreUsuarioLower" to publico.nombreUsuario.lowercase(Locale.ROOT),
            "fotoUrl" to publico.fotoUrl,
            "edadVisible" to publico.edadVisible,
            "pais" to publico.pais,
            "ciudad" to publico.ciudad,
            "carrera" to publico.carrera,
            "institucion" to publico.institucion,
            "mostrarEstadisticas" to publico.mostrarEstadisticas,
            "nivelActual" to publico.nivelActual,
            "xpTotal" to publico.xpTotal,
            "tituloHeroe" to publico.tituloHeroe,
            "rachaDias" to publico.rachaDias,
            "misionesCompletadas" to publico.misionesCompletadas,
            "totalMisiones" to publico.totalMisiones,
            "asignaturas" to publico.asignaturas,
            "trofeosObtenidos" to trofeosMap,
            "latitudAproximada" to if (tieneProximidad) publico.latitudAproximada else FieldValue.delete(),
            "longitudAproximada" to if (tieneProximidad) publico.longitudAproximada else FieldValue.delete(),
            "ubicacionActualizadaEn" to if (tieneProximidad) publico.ubicacionActualizadaEn else FieldValue.delete()
        )
        firestore.collection(COLECCION_PUBLICOS).document(uid).set(datosPublicosMap, SetOptions.merge()).await()
    }

    private fun validarCamposPerfil(datos: DatosRegistroLore): String? = when {
        datos.nombre.trim().length < 2 -> "Ingresa tu nombre."
        datos.apellido.trim().length < 2 -> "Ingresa tu apellido."
        datos.fechaNacimiento.trim().length < 8 -> "Selecciona tu fecha de nacimiento."
        datos.edad !in 5..110 -> "Ingresa una edad válida."
        datos.pais.trim().length < 2 -> "Ingresa tu país."
        datos.ciudad.trim().length < 2 -> "Ingresa tu ciudad."
        datos.carrera.trim().length < 2 -> "Ingresa tu carrera."
        datos.institucion.trim().length < 2 -> "Ingresa tu institución."
        else -> null
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapearDocumentoAPrivados(
        data: Map<String, Any>?,
        fallbackPublico: PerfilPublicoUsuario,
        correo: String
    ): DatosPrivadosUsuario {
        val privMap = data?.get("privacidad") as? Map<*, *>
        val legacyUbicacion = privMap?.get("mostrarUbicacion") as? Boolean ?: true
        val legacyEstudios = privMap?.get("mostrarEstudios") as? Boolean ?: true

        val privacidad = PrivacidadPerfil(
            visibilidadNombre = VisibilidadNombre.desdeClave(privMap?.get("visibilidadNombre") as? String),
            mostrarEdad = privMap?.get("mostrarEdad") as? Boolean ?: false,
            mostrarPais = privMap?.get("mostrarPais") as? Boolean ?: legacyUbicacion,
            mostrarCiudad = privMap?.get("mostrarCiudad") as? Boolean ?: legacyUbicacion,
            mostrarInstitucion = privMap?.get("mostrarInstitucion") as? Boolean ?: legacyEstudios,
            mostrarCarrera = privMap?.get("mostrarCarrera") as? Boolean ?: legacyEstudios,
            mostrarAsignaturas = privMap?.get("mostrarAsignaturas") as? Boolean ?: true,
            mostrarEstadisticas = privMap?.get("mostrarEstadisticas") as? Boolean ?: true,
            mostrarTrofeos = privMap?.get("mostrarTrofeos") as? Boolean ?: true,
            compartirProximidadCampus = privMap?.get("compartirProximidadCampus") as? Boolean ?: false
        )

        val nombreFallback = fallbackPublico.nombreVisible.removePrefix("@").substringBefore(" ")
            .ifBlank { correo.substringBefore("@").replaceFirstChar { it.titlecase(Locale.getDefault()) } }

        return DatosPrivadosUsuario(
            nombre = (data?.get("nombre") as? String)?.ifBlank { nombreFallback } ?: nombreFallback,
            apellido = data?.get("apellido") as? String ?: "",
            nombreUsuario = (data?.get("nombreUsuario") as? String)?.ifBlank { fallbackPublico.nombreUsuario }
                ?: fallbackPublico.nombreUsuario.ifBlank { correo.substringBefore("@") },
            fechaNacimiento = data?.get("fechaNacimiento") as? String ?: "",
            edad = (data?.get("edad") as? Number)?.toInt() ?: (fallbackPublico.edadVisible ?: 0),
            pais = (data?.get("pais") as? String) ?: fallbackPublico.pais,
            ciudad = (data?.get("ciudad") as? String) ?: fallbackPublico.ciudad,
            carrera = (data?.get("carrera") as? String) ?: fallbackPublico.carrera,
            institucion = (data?.get("institucion") as? String) ?: fallbackPublico.institucion,
            privacidad = privacidad
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapearDocumentoAPerfilPublico(uid: String, data: Map<String, Any>?): PerfilPublicoUsuario? {
        if (data == null) return null
        val asignaturas = (data["asignaturas"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val amigosUids = (data["amigosUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val trofeosRaw = (data["trofeosObtenidos"] as? List<*>)?.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            TrofeoPublico(
                id = (map["id"] as? Number)?.toInt() ?: 0,
                titulo = map["titulo"] as? String ?: "",
                rango = map["rango"] as? String ?: ""
            )
        }.orEmpty()

        val usuario = data["nombreUsuario"] as? String ?: ""
        val nombreVis = (data["nombreVisible"] as? String)?.takeIf { it.isNotBlank() }
            ?: (data["nombre"] as? String)?.takeIf { it.isNotBlank() }
            ?: if (usuario.isNotBlank()) "@$usuario" else ""

        return PerfilPublicoUsuario(
            uid = data["uid"] as? String ?: uid,
            nombreVisible = nombreVis,
            nombreUsuario = usuario,
            fotoUrl = data["fotoUrl"] as? String ?: "",
            edadVisible = (data["edadVisible"] as? Number)?.toInt()?.takeIf { it > 0 },
            pais = data["pais"] as? String ?: "",
            ciudad = data["ciudad"] as? String ?: "",
            carrera = data["carrera"] as? String ?: "",
            institucion = data["institucion"] as? String ?: "",
            mostrarEstadisticas = data["mostrarEstadisticas"] as? Boolean ?: true,
            nivelActual = (data["nivelActual"] as? Number)?.toInt() ?: 0,
            xpTotal = (data["xpTotal"] as? Number)?.toInt() ?: 0,
            tituloHeroe = data["tituloHeroe"] as? String ?: "",
            rachaDias = (data["rachaDias"] as? Number)?.toInt() ?: 0,
            misionesCompletadas = (data["misionesCompletadas"] as? Number)?.toInt() ?: 0,
            totalMisiones = (data["totalMisiones"] as? Number)?.toInt() ?: 0,
            asignaturas = asignaturas,
            trofeosObtenidos = trofeosRaw,
            amigosUids = amigosUids,
            latitudAproximada = (data["latitudAproximada"] as? Number)?.toDouble(),
            longitudAproximada = (data["longitudAproximada"] as? Number)?.toDouble(),
            ubicacionActualizadaEn = (data["ubicacionActualizadaEn"] as? Number)?.toLong() ?: 0L
        )
    }
}