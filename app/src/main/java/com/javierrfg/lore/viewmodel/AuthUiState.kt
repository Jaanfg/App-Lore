package com.javierrfg.lore.viewmodel

data class AuthUiState(
    val estaAutenticado: Boolean = false,
    val uid: String = "",
    val correoUsuario: String = "",
    val cargando: Boolean = false,
    val mensajeError: String? = null
)