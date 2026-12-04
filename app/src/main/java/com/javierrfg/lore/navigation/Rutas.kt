package com.javierrfg.lore.navigation

object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val INICIO = "inicio"
    const val LISTADO = "listado"
    const val FORMULARIO_NUEVO = "formulario_nuevo"
    const val FORMULARIO_CON_FECHA = "formulario_fecha/{fecha}"
    const val FORMULARIO_EDITAR = "formulario_editar/{itemId}"
    const val DETALLE = "detalle/{itemId}"
    const val PERFIL = "perfil"
    const val RECOMPENSAS = "recompensas"
    const val CALENDARIO = "calendario"

    fun crearRutaDetalle(itemId: Int): String = "detalle/$itemId"

    fun crearRutaEditar(itemId: Int): String = "formulario_editar/$itemId"

    fun crearRutaFormularioConFecha(fecha: String): String = "formulario_fecha/$fecha"
}