package com.jaanfg.lore.widget

import android.app.Activity
import android.content.Context
import androidx.glance.appwidget.updateAll

data class EstadoWidgetLore(
    val autenticado: Boolean = false,
    val rachaDias: Int = 0,
    val rachaAseguradaHoy: Boolean = false,
    val nivelActual: Int = 1,
    val xpTotal: Int = 0,
    val xpSemanal: Int = 0,
    val pendientes: Int = 0,
    val proximaMisionTitulo: String = "",
    val proximaMisionFecha: String = "",
    val diasSemanaCumplidos: Int = 0,
    val cofreDomingoListo: Boolean = false
)

object LoreWidgetStateStore {

    const val EXTRA_DESTINO_WIDGET = "lore_extra_destino_widget"
    const val DESTINO_ENFOQUE = "reino_saber_enfoque"

    private const val PREFS_WIDGET = "lore_widget_snapshot_prefs"
    private const val KEY_AUTENTICADO = "autenticado"
    private const val KEY_RACHA_DIAS = "racha_dias"
    private const val KEY_RACHA_HOY = "racha_asegurada_hoy"
    private const val KEY_NIVEL = "nivel_actual"
    private const val KEY_XP = "xp_total"
    private const val KEY_XP_SEMANAL = "xp_semanal"
    private const val KEY_PENDIENTES = "pendientes"
    private const val KEY_PROX_TITULO = "prox_mision_titulo"
    private const val KEY_PROX_FECHA = "prox_mision_fecha"
    private const val KEY_DIAS_SEMANA = "dias_semana"
    private const val KEY_COFRE_LISTO = "cofre_domingo_listo"

    suspend fun guardarYActualizarWidget(context: Context, estado: EstadoWidgetLore) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_AUTENTICADO, estado.autenticado)
            .putInt(KEY_RACHA_DIAS, estado.rachaDias)
            .putBoolean(KEY_RACHA_HOY, estado.rachaAseguradaHoy)
            .putInt(KEY_NIVEL, estado.nivelActual)
            .putInt(KEY_XP, estado.xpTotal)
            .putInt(KEY_XP_SEMANAL, estado.xpSemanal)
            .putInt(KEY_PENDIENTES, estado.pendientes)
            .putString(KEY_PROX_TITULO, estado.proximaMisionTitulo)
            .putString(KEY_PROX_FECHA, estado.proximaMisionFecha)
            .putInt(KEY_DIAS_SEMANA, estado.diasSemanaCumplidos)
            .putBoolean(KEY_COFRE_LISTO, estado.cofreDomingoListo)
            .apply()

        runCatching {
            LoreRachaWidget().updateAll(appContext)
        }
    }

    fun leerEstado(context: Context): EstadoWidgetLore {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
        return EstadoWidgetLore(
            autenticado = prefs.getBoolean(KEY_AUTENTICADO, false),
            rachaDias = prefs.getInt(KEY_RACHA_DIAS, 0),
            rachaAseguradaHoy = prefs.getBoolean(KEY_RACHA_HOY, false),
            nivelActual = prefs.getInt(KEY_NIVEL, 1),
            xpTotal = prefs.getInt(KEY_XP, 0),
            xpSemanal = prefs.getInt(KEY_XP_SEMANAL, 0),
            pendientes = prefs.getInt(KEY_PENDIENTES, 0),
            proximaMisionTitulo = prefs.getString(KEY_PROX_TITULO, "").orEmpty(),
            proximaMisionFecha = prefs.getString(KEY_PROX_FECHA, "").orEmpty(),
            diasSemanaCumplidos = prefs.getInt(KEY_DIAS_SEMANA, 0),
            cofreDomingoListo = prefs.getBoolean(KEY_COFRE_LISTO, false)
        )
    }

    fun consumirDestinoPendiente(activity: Activity?): String? {
        val intent = activity?.intent ?: return null
        val destino = intent.getStringExtra(EXTRA_DESTINO_WIDGET)
        if (!destino.isNullOrBlank()) {
            intent.removeExtra(EXTRA_DESTINO_WIDGET)
        }
        return destino
    }
}