package com.javierrfg.lore.viewmodel

import com.javierrfg.lore.model.DatosPrivadosUsuario
import com.javierrfg.lore.model.PerfilPublicoUsuario

data class AuthUiState(
    val estaAutenticado: Boolean = false,
    val uid: String = "",
    val correoUsuario: String = "",
    val proveedorAuth: String = "lore",
    val cargando: Boolean = false,
    val eliminandoCuenta: Boolean = false,
    val mensajeError: String? = null,
    val mensajeInfo: String? = null,
    val mensajePerfil: String? = null,
    val perfilCargado: Boolean = false,
    val requiereCompletarPerfil: Boolean = false,
    val requiereVerificarCorreo: Boolean = false,
    val datosPrivados: DatosPrivadosUsuario = DatosPrivadosUsuario(),
    val perfilPublico: PerfilPublicoUsuario = PerfilPublicoUsuario(),
    val fotoLocalPath: String? = null,
    val verificandoUsuario: Boolean = false,
    val usuarioDisponible: Boolean? = null,
    val amigos: List<PerfilPublicoUsuario> = emptyList(),
    val resultadosBusquedaAmigos: List<PerfilPublicoUsuario> = emptyList(),
    val buscandoAmigos: Boolean = false,
    val perfilAmigoSeleccionado: PerfilPublicoUsuario? = null
) {
    val avatarParaMostrar: Any?
        get() = perfilPublico.fotoUrl.takeIf { it.isNotBlank() }
            ?: fotoLocalPath?.takeIf { it.isNotBlank() }

    val nombreSaludo: String
        get() = datosPrivados.nombreSaludo
}