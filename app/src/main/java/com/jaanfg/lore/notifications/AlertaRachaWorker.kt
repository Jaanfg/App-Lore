package com.jaanfg.lore.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jaanfg.lore.widget.LoreWidgetStateStore
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class AlertaRachaWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val estado = LoreWidgetStateStore.leerEstado(applicationContext)

        if (estado.autenticado && estado.rachaDias > 0 && !estado.rachaAseguradaHoy) {
            mostrarNotificacionRacha(applicationContext, estado.rachaDias)
        }

        // Reprograma automáticamente para mañana a las 20:00
        if (estado.autenticado) {
            AlertaRachaScheduler.programarSiguienteAlerta(applicationContext, forzarManana = true)
        }

        return Result.success()
    }

    private fun mostrarNotificacionRacha(context: Context, rachaDias: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permitido = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!permitido) return
        }

        asegurarCanal(context)

        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

        val pendingIntent = if (launchIntent != null) {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        val textoDias = if (rachaDias == 1) "1 día" else "$rachaDias días"
        val notificacion = NotificationCompat.Builder(context, CANAL_ALERTA_RACHA)
            .setSmallIcon(context.applicationInfo.icon)
            .setContentTitle("🔥 ¡Tu racha de $textoDias se apaga pronto!")
            .setContentText("Quedan 4 horas para medianoche. Completa una misión o bloque de 15 min para salvarla.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Quedan 4 horas para medianoche. Completa una misión o un bloque de 15 minutos en Lore para mantener viva tu racha de $textoDias."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notificacion)
        }
    }

    private fun asegurarCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val canal = NotificationChannel(
                CANAL_ALERTA_RACHA,
                "Alertas de Racha",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Recordatorio a las 20:00 si tu racha de estudio corre peligro."
            }
            manager.createNotificationChannel(canal)
        }
    }

    companion object {
        const val CANAL_ALERTA_RACHA = "lore_alerta_racha_v1"
        private const val NOTIFICATION_ID = 4108
    }
}

object AlertaRachaScheduler {

    private const val WORK_NAME = "lore_alerta_racha_20h"
    private val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")

    fun programarSiguienteAlerta(context: Context, forzarManana: Boolean = false) {
        val ahora = ZonedDateTime.now(ZONA_CHILE)
        var objetivo = ahora.withHour(20).withMinute(0).withSecond(0).withNano(0)
        if (forzarManana || !objetivo.isAfter(ahora)) {
            objetivo = objetivo.plusDays(1)
        }
        val retrasoMs = Duration.between(ahora, objetivo).toMillis().coerceAtLeast(60_000L)

        val solicitud = OneTimeWorkRequestBuilder<AlertaRachaWorker>()
            .setInitialDelay(retrasoMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            solicitud
        )
    }

    fun cancelar(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
    }
}