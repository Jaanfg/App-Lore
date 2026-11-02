package com.javierrfg.studyquest.navigation

object Rutas {
    const val INICIO = "inicio"
    const val LISTADO = "listado"
    const val FORMULARIO = "formulario"
    const val PERFIL = "perfil"
    const val DETALLE = "detalle/{itemId}"

    fun crearRutaDetalle(itemId: Int): String {
        return "detalle/$itemId"
    }
}