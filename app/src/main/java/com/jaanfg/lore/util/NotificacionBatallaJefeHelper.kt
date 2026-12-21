package com.jaanfg.lore.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Locale

object NotificacionBatallaJefeHelper {

    private const val CANAL_ID = "lore_batalla_jefe_live"
    private const val CANAL_NOMBRE = "Batalla contra Jefe"
    private const val CANAL_DESC =
        "Progreso de vida (HP) del jefe en la pantalla de bloqueo durante tus sesiones de enfoque."

    fun idParaMision(itemId: Int): Int = 4300 + (itemId and 0xFF)

    fun asegurarCanal(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val canal = NotificationChannel(
            CANAL_ID,
            CANAL_NOMBRE,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = CANAL_DESC
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(canal)
    }

    fun actualizarHpJefe(
        context: Context,
        itemId: Int,
        nombreJefe: String,
        tituloMision: String,
        hpActual: Int,
        hpMaximo: Int,
        segundosRestantes: Int,
        escudoRealActivo: Boolean,
        esIngles: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        asegurarCanal(context)

        val hpSafeMax = hpMaximo.coerceAtLeast(1)
        val hpSafe = hpActual.coerceIn(0, hpSafeMax)
        val minutos = segundosRestantes.coerceAtLeast(0) / 60
        val segundos = segundosRestantes.coerceAtLeast(0) % 60
        val tiempo = String.format(Locale.US, "%02d:%02d", minutos, segundos)

        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                idParaMision(itemId),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val etiquetaEscudo = when {
            escudoRealActivo && esIngles -> " · Royal Shield ON"
            escudoRealActivo -> " · Escudo Real"
            else -> ""
        }

        val titulo = "$nombreJefe · $hpSafe/$hpSafeMax HP"
        val texto = if (esIngles) {
            "$tituloMision · $tiempo left$etiquetaEscudo"
        } else {
            "$tituloMision · $tiempo rest.$etiquetaEscudo"
        }

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setSubText(if (esIngles) "Focus Battle" else "Batalla de Enfoque")
            .setProgress(hpSafeMax, hpSafe, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .apply {
                if (pendingIntent != null) setContentIntent(pendingIntent)
            }
            .build()

        try {
            NotificationManagerCompat.from(context).notify(idParaMision(itemId), notificacion)
        } catch (_: SecurityException) {
            // Permiso revocado por el usuario en tiempo de ejecución
        }
    }

    fun notificarVictoria(
        context: Context,
        itemId: Int,
        nombreJefe: String,
        tituloMision: String,
        esIngles: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        asegurarCanal(context)

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(
                if (esIngles) "Victory! $nombreJefe defeated" else "¡Victoria! $nombreJefe derrotado"
            )
            .setContentText(tituloMision)
            .setAutoCancel(true)
            .setOngoing(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(idParaMision(itemId), notificacion)
        } catch (_: SecurityException) {
            // Permiso revocado por el usuario en tiempo de ejecución
        }
    }

    fun cancelar(context: Context, itemId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(idParaMision(itemId))
        }
    }

    fun estaPantallaEncendida(context: Context): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return power.isInteractive
    }

    // --- Modo Escudo Real (No Molestar / DND) ---

    fun tienePermisoDnd(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun abrirAjustesPermisoDnd(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun activarEscudoReal(context: Context): Int? {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return null
        if (!nm.isNotificationPolicyAccessGranted) return null
        return runCatching {
            val previo = nm.currentInterruptionFilter
            if (previo != NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            }
            previo
        }.getOrNull()
    }

    fun restaurarEscudoReal(context: Context, filtroPrevio: Int?) {
        if (filtroPrevio == null) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        runCatching {
            nm.setInterruptionFilter(filtroPrevio)
        }
    }
}