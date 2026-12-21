package com.jaanfg.lore.navigation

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
    const val ASIGNATURAS = "asignaturas"
    const val ORACULO = "oraculo"
    const val REINO_SABER = "reino_saber"
    const val LORE_PRO = "lore_pro"
    const val MAPA_REINO = "mapa_reino"

    // Grimorio de Estudio
    const val GRIMORIO = "grimorio"
    const val GRIMORIO_NUEVO = "grimorio_nuevo"
    const val GRIMORIO_EDITAR = "grimorio_editar/{cronicaId}"

    // Tablero Medieval de 36 casillas
    const val TABLERO = "tablero"

    fun crearRutaDetalle(itemId: Int): String = "detalle/$itemId"

    fun crearRutaEditar(itemId: Int): String = "formulario_editar/$itemId"

    fun crearRutaFormularioConFecha(fecha: String): String = "formulario_fecha/$fecha"

    fun crearRutaEditarGrimorio(cronicaId: String): String = "grimorio_editar/$cronicaId"
}
// FIN DE Rutas.kt