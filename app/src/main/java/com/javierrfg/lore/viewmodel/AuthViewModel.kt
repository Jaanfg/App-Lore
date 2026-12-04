package com.javierrfg.lore.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    init {
        verificarSesionActiva()
    }

    private fun verificarSesionActiva() {
        val usuarioActual = auth.currentUser
        _authState.value = AuthUiState(
            estaAutenticado = usuarioActual != null,
            uid = usuarioActual?.uid ?: "",
            correoUsuario = usuarioActual?.email ?: ""
        )
    }

    fun limpiarError() {
        _authState.update { it.copy(mensajeError = null) }
    }

    fun iniciarSesion(correo: String, contrasena: String) {
        val correoLimpio = correo.trim()
        if (correoLimpio.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches()) {
            _authState.update { it.copy(mensajeError = "Ingresa un correo electrónico válido.") }
            return
        }
        if (contrasena.length < 8) {
            _authState.update { it.copy(mensajeError = "La contraseña debe tener al menos 8 caracteres.") }
            return
        }

        _authState.update { it.copy(cargando = true, mensajeError = null) }

        auth.signInWithEmailAndPassword(correoLimpio, contrasena)
            .addOnCompleteListener { tarea ->
                if (tarea.isSuccessful) {
                    val user = auth.currentUser
                    _authState.value = AuthUiState(
                        estaAutenticado = true,
                        uid = user?.uid ?: "",
                        correoUsuario = user?.email ?: correoLimpio,
                        cargando = false
                    )
                } else {
                    _authState.update {
                        it.copy(
                            cargando = false,
                            mensajeError = "Credenciales incorrectas o cuenta no registrada."
                        )
                    }
                }
            }
    }

    fun registrarUsuario(correo: String, contrasena: String, confirmarContrasena: String) {
        val correoLimpio = correo.trim()
        if (correoLimpio.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches()) {
            _authState.update { it.copy(mensajeError = "Ingresa un correo electrónico válido.") }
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

        _authState.update { it.copy(cargando = true, mensajeError = null) }

        auth.createUserWithEmailAndPassword(correoLimpio, contrasena)
            .addOnCompleteListener { tarea ->
                if (tarea.isSuccessful) {
                    val user = auth.currentUser
                    _authState.value = AuthUiState(
                        estaAutenticado = true,
                        uid = user?.uid ?: "",
                        correoUsuario = user?.email ?: correoLimpio,
                        cargando = false
                    )
                } else {
                    val detalle = tarea.exception?.localizedMessage
                        ?: "No fue posible registrar la cuenta. Verifica si el correo ya existe."
                    _authState.update {
                        it.copy(
                            cargando = false,
                            mensajeError = detalle
                        )
                    }
                }
            }
    }

    fun cerrarSesion() {
        auth.signOut()
        _authState.value = AuthUiState(
            estaAutenticado = false,
            uid = "",
            correoUsuario = "",
            cargando = false,
            mensajeError = null
        )
    }
}