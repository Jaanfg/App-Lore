package com.javierrfg.lore.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.javierrfg.lore.model.DatosPrivadosUsuario
import com.javierrfg.lore.model.DatosRegistroLore
import com.javierrfg.lore.model.PerfilPublicoUsuario
import com.javierrfg.lore.model.PrivacidadPerfil
import com.javierrfg.lore.model.TrofeoPublico
import com.javierrfg.lore.model.VisibilidadNombre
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
    val tituloHeroe: String = "Aprendiz del Gremio",
    val rachaDias: Int = 0,
    val misionesCompletadas: Int = 0,
    val totalMisiones: Int = 0,
    val asignaturas: List<String> = emptyList(),
    val trofeosObtenidos: List<TrofeoPublico> = emptyList()
)

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private var ultimoResumenLocal = ResumenEstadisticasLocal()
    private var resumenInicializado = false

    companion object {
        const val DOMINIO_LORE = "@lore.cl"
        const val SIGNOS_PERMITIDOS = "._!#\$%&*+-?"
        private const val COLECCION_USERNAMES = "usernames"
        private const val COLECCION_PUBLICOS = "usuarios_publicos"
        private const val COLECCION_PRIVADOS = "usuarios_privados"
        private const val PREFS_AVATAR = "lore_avatar_prefs"

        fun limpiarNombreUsuario(entrada: String): String = entrada.trim().replace(" ", "")

        fun claveUsuario(entrada: String): String = limpiarNombreUsuario(entrada).lowercase(Locale.ROOT)

        fun construirCorreoLore(nombreUsuario: String): String {
            val limpio = limpiarNombreUsuario(nombreUsuario)
            if (limpio.isBlank()) return ""
            val lower = limpio.lowercase(Locale.ROOT)
            val local = buildString {
                lower.forEachIndexed { index, c ->
                    when {
                        c in 'a'..'z' || c in '0'..'9' || c == '_' -> append(c)
                        c == '-' && index > 0 && index < lower.lastIndex -> append('-')
                        c == '.' && index > 0 && index < lower.lastIndex && lower[index - 1] != '.' -> append('.')
                        else -> append("s${c.code}")
                    }
                }
            }
            val base = if (local.isBlank()) "user" else local
            return "$base$DOMINIO_LORE"
        }

        fun obtenerFaltantesUsuario(nombreUsuario: String, esIngles: Boolean = false): List<String> {
            val limpio = nombreUsuario.trim()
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
                    if (esIngles) "Only letters, numbers, and signs ($SIGNOS_PERMITIDOS)"
                    else "Solo letras, números y signos ($SIGNOS_PERMITIDOS)"
                )
            }
            if (!limpio.any { it in 'a'..'z' }) {
                faltantes.add(if (esIngles) "At least 1 lowercase letter (a-z)" else "Al menos 1 letra minúscula (a-z)")
            }
            if (!limpio.any { it in 'A'..'Z' }) {
                faltantes.add(if (esIngles) "At least 1 uppercase letter (A-Z)" else "Al menos 1 letra mayúscula (A-Z)")
            }
            if (!limpio.any { it in '0'..'9' }) {
                faltantes.add(if (esIngles) "At least 1 number (0-9)" else "Al menos 1 número (0-9)")
            }
            if (!limpio.any { it in SIGNOS_PERMITIDOS }) {
                faltantes.add(if (esIngles) "At least 1 sign ($SIGNOS_PERMITIDOS)" else "Al menos 1 signo ($SIGNOS_PERMITIDOS)")
            }
            return faltantes
        }
    }

    init {
        verificarSesionActiva()
    }

    private fun verificarSesionActiva() {
        val usuarioActual = auth.currentUser
        if (usuarioActual == null) {
            _authState.value = AuthUiState(estaAutenticado = false, perfilCargado = true)
            return
        }

        val proveedor = if (usuarioActual.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) "google" else "lore"
        val correo = usuarioActual.email.orEmpty()
        val nombrePorDefecto = usuarioActual.displayName
            ?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
            ?: correo.substringBefore("@").replaceFirstChar { it.titlecase(Locale.getDefault()) }
        val usuarioBase = correo.substringBefore("@")
        val privadosBase = DatosPrivadosUsuario(nombre = nombrePorDefecto, nombreUsuario = usuarioBase)

        _authState.value = AuthUiState(
            estaAutenticado = true,
            uid = usuarioActual.uid,
            correoUsuario = correo,
            proveedorAuth = proveedor,
            perfilCargado = false,
            datosPrivados = privadosBase,
            perfilPublico = PerfilPublicoUsuario(
                uid = usuarioActual.uid,
                nombreVisible = privadosBase.calcularNombrePublico(),
                nombreUsuario = usuarioBase,
                fotoUrl = usuarioActual.photoUrl?.toString().orEmpty()
            )
        )
        cargarPerfilDesdeFirestore(usuarioActual.uid, correo, proveedor, esNuevoGoogle = false)
    }

    fun cargarFotoLocalGuardada(context: Context, uid: String) {
        if (uid.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_AVATAR, Context.MODE_PRIVATE)
        val rutaValida = prefs.getString("avatar_$uid", null)?.takeIf { File(it).exists() }
        _authState.update { it.copy(fotoLocalPath = rutaValida) }
    }

    fun limpiarError() = _authState.update { it.copy(mensajeError = null) }
    fun limpiarMensajePerfil() = _authState.update { it.copy(mensajePerfil = null) }
    fun resetearDisponibilidadUsuario() = _authState.update { it.copy(usuarioDisponible = null, verificandoUsuario = false) }
    fun limpiarPerfilAmigoSeleccionado() = _authState.update { it.copy(perfilAmigoSeleccionado = null) }
    fun limpiarBusquedaAmigos() = _authState.update { it.copy(resultadosBusquedaAmigos = emptyList(), buscandoAmigos = false) }

    fun validarFormatoUsuario(nombreUsuario: String): String? {
        val faltantes = obtenerFaltantesUsuario(nombreUsuario, esIngles = false)
        return if (faltantes.isEmpty()) null else "Tu usuario debe cumplir con: ${faltantes.joinToString(", ")}."
    }

    fun verificarDisponibilidadUsuario(nombreUsuario: String) {
        val limpio = limpiarNombreUsuario(nombreUsuario)
        val errorFormato = validarFormatoUsuario(limpio)
        if (errorFormato != null) {
            _authState.update { it.copy(verificandoUsuario = false, usuarioDisponible = false, mensajeError = errorFormato) }
            return
        }

        val clave = claveUsuario(limpio)
        viewModelScope.launch {
            _authState.update { it.copy(verificandoUsuario = true, mensajeError = null) }
            val disponible = consultarDisponibilidadEnFirestore(clave)
            _authState.update {
                it.copy(
                    verificandoUsuario = false,
                    usuarioDisponible = disponible,
                    mensajeError = if (!disponible) "El usuario @$limpio ya está en uso. Prueba con otro." else null
                )
            }
        }
    }

    private suspend fun consultarDisponibilidadEnFirestore(clave: String): Boolean {
        return try {
            val doc = firestore.collection(COLECCION_USERNAMES).document(clave).get().await()
            val uidActual = auth.currentUser?.uid
            !doc.exists() || (uidActual != null && doc.getString("uid") == uidActual)
        } catch (_: Exception) {
            true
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
            _authState.update { it.copy(cargando = true, mensajeError = null) }

            val correoFinal = if (entradaLimpia.contains("@")) {
                entradaLimpia
            } else {
                val clave = claveUsuario(entradaLimpia)
                val correoRegistrado = runCatching {
                    firestore.collection(COLECCION_USERNAMES).document(clave).get().await().getString("correo")
                }.getOrNull()
                if (!correoRegistrado.isNullOrBlank()) correoRegistrado else construirCorreoLore(entradaLimpia)
            }

            if (correoFinal.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correoFinal).matches()) {
                _authState.update { it.copy(cargando = false, mensajeError = "Ingresa tu usuario Lore o un correo válido.") }
                return@launch
            }

            try {
                auth.signInWithEmailAndPassword(correoFinal, contrasena).await()
                val user = auth.currentUser
                val uid = user?.uid.orEmpty()
                val correoReal = user?.email ?: correoFinal
                _authState.update {
                    it.copy(
                        estaAutenticado = true,
                        uid = uid,
                        correoUsuario = correoReal,
                        proveedorAuth = "lore",
                        cargando = false,
                        mensajeError = null,
                        requiereCompletarPerfil = false
                    )
                }
                cargarPerfilDesdeFirestore(uid, correoReal, "lore", esNuevoGoogle = false)
            } catch (_: Exception) {
                _authState.update { it.copy(cargando = false, mensajeError = "Credenciales incorrectas o cuenta no registrada.") }
            }
        }
    }

    fun iniciarSesionConGoogle(idToken: String) {
        if (idToken.isBlank()) {
            _authState.update { it.copy(mensajeError = "No se pudo obtener la credencial de Google.") }
            return
        }

        _authState.update { it.copy(cargando = true, mensajeError = null) }
        val credencial = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credencial).addOnCompleteListener { tarea ->
            if (tarea.isSuccessful) {
                val user = auth.currentUser
                val uid = user?.uid.orEmpty()
                val correoReal = user?.email.orEmpty()
                val partesNombre = user?.displayName.orEmpty().trim().split(" ").filter { it.isNotBlank() }
                val usuarioSugerido = correoReal.substringBefore("@").replace(" ", "")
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
                        mensajeError = null,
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

    fun mostrarErrorGoogle(mensaje: String) = _authState.update { it.copy(cargando = false, mensajeError = mensaje) }

    fun registrarCuentaLore(
        context: Context,
        datos: DatosRegistroLore,
        contrasena: String,
        confirmarContrasena: String,
        fotoUri: Uri?
    ) {
        val usuarioLimpio = limpiarNombreUsuario(datos.nombreUsuario)
        validarFormatoUsuario(usuarioLimpio)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }
        if (contrasena.length < 8) {
            _authState.update { it.copy(mensajeError = "La contraseña debe tener al menos 8 caracteres.") }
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
        val correoLore = construirCorreoLore(usuarioLimpio)

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null) }
            if (!consultarDisponibilidadEnFirestore(clave)) {
                _authState.update {
                    it.copy(cargando = false, usuarioDisponible = false, mensajeError = "El usuario @$usuarioLimpio ya existe. Elige otro nombre de usuario.")
                }
                return@launch
            }

            try {
                val user = auth.createUserWithEmailAndPassword(correoLore, contrasena).await().user
                    ?: throw IllegalStateException("Usuario no creado")
                val uid = user.uid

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

                val rutaFotoLocal = fotoUri?.let { guardarFotoEnInterno(context, it, uid) }
                val publico = construirPerfilPublicoFiltrado(uid, privados, "", emptyList(), ultimoResumenLocal)
                guardarPrivadoYPublicoEnFirestore(uid, correoLore, "lore", privados, publico)

                _authState.value = AuthUiState(
                    estaAutenticado = true,
                    uid = uid,
                    correoUsuario = correoLore,
                    proveedorAuth = "lore",
                    cargando = false,
                    perfilCargado = true,
                    requiereCompletarPerfil = false,
                    datosPrivados = privados,
                    perfilPublico = publico,
                    fotoLocalPath = rutaFotoLocal
                )
            } catch (_: FirebaseAuthUserCollisionException) {
                _authState.update {
                    it.copy(cargando = false, usuarioDisponible = false, mensajeError = "El correo $correoLore ya está registrado. Elige otro nombre de usuario.")
                }
            } catch (e: Exception) {
                _authState.update {
                    it.copy(cargando = false, mensajeError = e.localizedMessage ?: "No fue posible registrar la cuenta. Intenta nuevamente.")
                }
            }
        }
    }

    fun completarPerfilGoogle(context: Context, datos: DatosRegistroLore, fotoUri: Uri?) {
        val user = auth.currentUser ?: return
        val uid = user.uid
        val usuarioLimpio = limpiarNombreUsuario(datos.nombreUsuario)
        validarFormatoUsuario(usuarioLimpio)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }
        validarCamposPerfil(datos)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }

        val clave = claveUsuario(usuarioLimpio)
        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null) }
            if (!consultarDisponibilidadEnFirestore(clave)) {
                _authState.update {
                    it.copy(cargando = false, usuarioDisponible = false, mensajeError = "El usuario @$usuarioLimpio ya está ocupado. Elige otro.")
                }
                return@launch
            }

            try {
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

                val rutaFotoLocal = fotoUri?.let { guardarFotoEnInterno(context, it, uid) }
                val fotoGoogle = user.photoUrl?.toString().orEmpty()
                val publico = construirPerfilPublicoFiltrado(uid, privados, fotoGoogle, _authState.value.perfilPublico.amigosUids, ultimoResumenLocal)
                guardarPrivadoYPublicoEnFirestore(uid, user.email.orEmpty(), "google", privados, publico)

                _authState.update {
                    it.copy(
                        cargando = false,
                        perfilCargado = true,
                        requiereCompletarPerfil = false,
                        datosPrivados = privados,
                        perfilPublico = publico,
                        fotoLocalPath = rutaFotoLocal ?: it.fotoLocalPath,
                        mensajeError = null
                    )
                }
            } catch (e: Exception) {
                _authState.update { it.copy(cargando = false, mensajeError = e.localizedMessage ?: "No se pudo guardar tu perfil.") }
            }
        }
    }

    fun actualizarPerfilExistente(context: Context, datos: DatosRegistroLore, nuevaFotoUri: Uri?) {
        val uid = _authState.value.uid
        if (uid.isBlank()) return
        validarCamposPerfil(datos)?.let { err ->
            _authState.update { it.copy(mensajeError = err) }
            return
        }

        viewModelScope.launch {
            _authState.update { it.copy(cargando = true, mensajeError = null, mensajePerfil = null) }
            try {
                val estadoActual = _authState.value
                val usuarioFinal = limpiarNombreUsuario(datos.nombreUsuario.ifBlank { estadoActual.datosPrivados.nombreUsuario })
                val rutaFotoLocal = nuevaFotoUri?.let { guardarFotoEnInterno(context, it, uid) } ?: estadoActual.fotoLocalPath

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

                val publico = construirPerfilPublicoFiltrado(
                    uid, privados, estadoActual.perfilPublico.fotoUrl, estadoActual.perfilPublico.amigosUids, ultimoResumenLocal
                )
                guardarPrivadoYPublicoEnFirestore(uid, estadoActual.correoUsuario, estadoActual.proveedorAuth, privados, publico)

                _authState.update {
                    it.copy(
                        cargando = false,
                        datosPrivados = privados,
                        perfilPublico = publico,
                        fotoLocalPath = rutaFotoLocal,
                        mensajePerfil = "Perfil actualizado correctamente."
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
        val publicoActualizado = construirPerfilPublicoFiltrado(
            uid, privadosActualizados, estadoActual.perfilPublico.fotoUrl, estadoActual.perfilPublico.amigosUids, ultimoResumenLocal
        )

        _authState.update { it.copy(datosPrivados = privadosActualizados, perfilPublico = publicoActualizado) }

        viewModelScope.launch {
            runCatching {
                guardarPrivadoYPublicoEnFirestore(uid, estadoActual.correoUsuario, estadoActual.proveedorAuth, privadosActualizados, publicoActualizado)
            }
        }
    }

    fun actualizarFotoPerfil(context: Context, nuevaFotoUri: Uri) {
        val uid = _authState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            val ruta = guardarFotoEnInterno(context, nuevaFotoUri, uid)
            if (ruta != null) {
                _authState.update { it.copy(fotoLocalPath = ruta, mensajePerfil = "Foto de perfil actualizada.") }
            } else {
                _authState.update { it.copy(mensajeError = "No se pudo guardar la imagen elegida.") }
            }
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
        if (uid.isBlank() || !estadoActual.perfilCargado || estadoActual.requiereCompletarPerfil || !cambioResumen) return

        val publicoFiltrado = construirPerfilPublicoFiltrado(
            uid, estadoActual.datosPrivados, estadoActual.perfilPublico.fotoUrl, estadoActual.perfilPublico.amigosUids, nuevoResumen
        )
        if (publicoFiltrado == estadoActual.perfilPublico) return

        _authState.update { it.copy(perfilPublico = publicoFiltrado) }
        viewModelScope.launch { runCatching { escribirDocumentoPublico(uid, publicoFiltrado) } }
    }

    fun sincronizarInventarioPrivado(monedas: Int, llaves: Int, escudosRacha: Int) {
        val uid = _authState.value.uid
        if (uid.isBlank() || !_authState.value.perfilCargado) return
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

    fun agregarAmigo(amigo: PerfilPublicoUsuario) {
        val uidPropio = _authState.value.uid
        if (uidPropio.isBlank() || amigo.uid == uidPropio) return
        viewModelScope.launch {
            try {
                firestore.collection(COLECCION_PUBLICOS).document(uidPropio)
                    .set(mapOf("amigosUids" to FieldValue.arrayUnion(amigo.uid)), SetOptions.merge()).await()
                val nuevosIds = (_authState.value.perfilPublico.amigosUids + amigo.uid).distinct()
                val nuevaLista = (_authState.value.amigos.filterNot { it.uid == amigo.uid } + amigo)
                    .sortedBy { it.etiquetaPrincipal.lowercase(Locale.ROOT) }
                _authState.update {
                    it.copy(
                        perfilPublico = it.perfilPublico.copy(amigosUids = nuevosIds),
                        amigos = nuevaLista,
                        mensajePerfil = "${amigo.etiquetaPrincipal} fue agregado a tu lista de amigos."
                    )
                }
            } catch (e: Exception) {
                _authState.update { it.copy(mensajeError = "No se pudo agregar al amigo: ${e.localizedMessage ?: ""}") }
            }
        }
    }

    fun eliminarAmigo(uidAmigo: String) {
        val uidPropio = _authState.value.uid
        if (uidPropio.isBlank()) return
        viewModelScope.launch {
            try {
                firestore.collection(COLECCION_PUBLICOS).document(uidPropio)
                    .update("amigosUids", FieldValue.arrayRemove(uidAmigo)).await()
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
                    val perfilPub = mapearDocumentoAPerfilPublico(uid, docPublico.data) ?: _authState.value.perfilPublico
                    val privados = mapearDocumentoAPrivados(docPrivado?.data, perfilPub, correo)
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
                } else {
                    val nombreBase = _authState.value.datosPrivados.nombre
                        .ifBlank { correo.substringBefore("@").replaceFirstChar { it.titlecase(Locale.getDefault()) } }
                    val usuarioBase = correo.substringBefore("@")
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
        resumen: ResumenEstadisticasLocal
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
            amigosUids = amigosUids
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
                "mostrarTrofeos" to p.mostrarTrofeos
            ),
            "ultimaActualizacion" to System.currentTimeMillis()
        )
        firestore.collection(COLECCION_PRIVADOS).document(uid).set(datosPrivadosMap, SetOptions.merge()).await()
        escribirDocumentoPublico(uid, publico)

        if (privados.nombreUsuario.isNotBlank()) {
            val clave = claveUsuario(privados.nombreUsuario)
            runCatching {
                firestore.collection(COLECCION_USERNAMES).document(clave).set(
                    mapOf("uid" to uid, "nombreUsuario" to privados.nombreUsuario, "correo" to correo, "actualizadoEn" to System.currentTimeMillis()),
                    SetOptions.merge()
                ).await()
            }
        }
    }

    private suspend fun escribirDocumentoPublico(uid: String, publico: PerfilPublicoUsuario) {
        val trofeosMap = publico.trofeosObtenidos.map { mapOf("id" to it.id, "titulo" to it.titulo, "rango" to it.rango) }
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
            "nombre" to FieldValue.delete(),
            "apellido" to FieldValue.delete(),
            "nombreCompleto" to FieldValue.delete(),
            "fechaNacimiento" to FieldValue.delete()
        )
        firestore.collection(COLECCION_PUBLICOS).document(uid).set(datosPublicosMap, SetOptions.merge()).await()
    }

    private suspend fun guardarFotoEnInterno(context: Context, uri: Uri, uid: String): String? = withContext(Dispatchers.IO) {
        try {
            val carpeta = File(context.filesDir, "avatares")
            if (!carpeta.exists()) carpeta.mkdirs()
            carpeta.listFiles()?.filter { it.name.startsWith("avatar_${uid}_") }?.forEach { it.delete() }

            val archivo = File(carpeta, "avatar_${uid}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                archivo.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null

            context.getSharedPreferences(PREFS_AVATAR, Context.MODE_PRIVATE).edit()
                .putString("avatar_$uid", archivo.absolutePath).apply()
            archivo.absolutePath
        } catch (_: Exception) {
            null
        }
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
            mostrarTrofeos = privMap?.get("mostrarTrofeos") as? Boolean ?: true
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
            amigosUids = amigosUids
        )
    }
}