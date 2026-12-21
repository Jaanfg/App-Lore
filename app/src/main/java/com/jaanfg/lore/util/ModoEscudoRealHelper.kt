package com.jaanfg.lore.util

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

object ModoEscudoRealHelper {

    private const val PREFS_ESCUDO = "lore_escudo_real_prefs"
    private const val KEY_FILTRO_PREVIO = "filtro_dnd_previo"
    private const val KEY_ESCUDO_ACTIVO = "escudo_real_activo"

    fun tienePermisoNoMolestar(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.isNotificationPolicyAccessGranted
    }

    fun abrirAjustesPermisoNoMolestar(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun activarEscudoReal(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!manager.isNotificationPolicyAccessGranted) return false

        val prefs = context.applicationContext.getSharedPreferences(PREFS_ESCUDO, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ESCUDO_ACTIVO, false)) {
            prefs.edit()
                .putInt(KEY_FILTRO_PREVIO, manager.currentInterruptionFilter)
                .putBoolean(KEY_ESCUDO_ACTIVO, true)
                .apply()
        }

        return runCatching {
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            true
        }.getOrDefault(false)
    }

    fun desactivarEscudoSiCorresponde(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_ESCUDO, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ESCUDO_ACTIVO, false)) return

        val filtroPrevio = prefs.getInt(KEY_FILTRO_PREVIO, NotificationManager.INTERRUPTION_FILTER_ALL)
        prefs.edit().putBoolean(KEY_ESCUDO_ACTIVO, false).apply()

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.isNotificationPolicyAccessGranted) {
            runCatching {
                manager.setInterruptionFilter(filtroPrevio)
            }
        }
    }
}