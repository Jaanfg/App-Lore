package com.javierrfg.lore.notifications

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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.javierrfg.lore.MainActivity
import com.javierrfg.lore.R
import com.javierrfg.lore.data.AppDatabase
import com.javierrfg.lore.data.Item
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Utilidades de fechas de misiones usando siempre la zona horaria de Chile.
 * Soporta formatos dd-MM-yyyy, dd-M-yyyy, d-M-yyyy, dd/MM/yyyy y yyyy-MM-dd.
 */
object FechasMisionesHelper {

    private val zonaChile: TimeZone = TimeZone.getTimeZone("America/Santiago")
    private const val MS_POR_DIA = 24L * 60L * 60L * 1000L

    fun hoyMedianocheMs(): Long {
        return Calendar.getInstance(zonaChile).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun claveHoy(): String {
        val cal = Calendar.getInstance(zonaChile)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun parsearFechaAMedianocheMs(fechaTexto: String): Long? {
        val limpio = fechaTexto.trim()
        if (limpio.isBlank()) return null
        val partes = limpio.split("-", "/")
        if (partes.size != 3) return null

        val p0 = partes[0].toIntOrNull() ?: return null
        val p1 = partes[1].toIntOrNull() ?: return null
        val p2 = partes[2].toIntOrNull() ?: return null

        val (dia, mes, anio) = when {
            p0 >= 1900 -> Triple(p2, p1, p0) // yyyy-MM-dd
            p2 >= 1900 -> Triple(p0, p1, p2) // dd-MM-yyyy o d-M-yyyy
            else -> return null
        }

        if (mes !in 1..12 || dia !in 1..31) return null

        return runCatching {
            Calendar.getInstance(zonaChile).apply {
                isLenient = false
                set(Calendar.YEAR, anio)
                set(Calendar.MONTH, mes - 1)
                set(Calendar.DAY_OF_MONTH, dia)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }.getOrNull()
    }

    /**
     * Días restantes hasta la fecha límite:
     * < 0 = atrasada, 0 = vence hoy, 2 = faltan 2 días.
     */
    fun diasHastaVencimiento(fechaTexto: String): Int? {
        val fechaMs = parsearFechaAMedianocheMs(fechaTexto) ?: return null
        val hoyMs = hoyMedianocheMs()
        return ((fechaMs - hoyMs).toDouble() / MS_POR_DIA.toDouble()).roundToInt()
    }

    fun estaAtrasada(fechaTexto: String): Boolean {
        val dias = diasHastaVencimiento(fechaTexto) ?: return false
        return dias < 0
    }

    fun construirHoraObjetivoMs(fechaBaseMedianocheMs: Long, desplazarDias: Int, horaDia: Int = 9): Long {
        return Calendar.getInstance(zonaChile).apply {
            timeInMillis = fechaBaseMedianocheMs
            add(Calendar.DAY_OF_YEAR, desplazarDias)
            set(Calendar.HOUR_OF_DAY, horaDia)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}

object NotificacionesLoreScheduler {

    const val CANAL_ID = "lore_recordatorios_misiones"
    private const val CANAL_NOMBRE = "Recordatorios de Misiones"
    private const val CANAL_DESCRIPCION = "Avisos 2 días antes, el mismo día y por misiones atrasadas."

    internal const val PREFS_NOTIF = "lore_notif_prefs"
    internal const val CLAVE_UID_ACTIVO = "uid_activo"

    private const val TRABAJO_PERIODICO = "lore_misiones_periodico"
    private const val TRABAJO_PROXIMO = "lore_misiones_proximo"
    private const val TRABAJO_INMEDIATO = "lore_misiones_inmediato"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                CANAL_NOMBRE,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CANAL_DESCRIPCION
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(canal)
        }
    }

    fun sincronizarRecordatorios(context: Context, uid: String, misiones: List<Item>) {
        if (uid.isBlank()) {
            cancelarRecordatorios(context)
            return
        }

        val appContext = context.applicationContext
        crearCanal(appContext)

        appContext.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
            .edit()
            .putString(CLAVE_UID_ACTIVO, uid)
            .apply()

        val workManager = WorkManager.getInstance(appContext)

        // Revisión periódica persistente (sobrevive al cierre de la app y reinicios del dispositivo)
        val trabajoPeriodico = PeriodicWorkRequestBuilder<MisionesRecordatorioWorker>(
            6L, TimeUnit.HOURS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            TRABAJO_PERIODICO,
            ExistingPeriodicWorkPolicy.KEEP,
            trabajoPeriodico
        )

        programarSiguienteAlertaExacta(appContext, misiones)

        // Si ya hay misiones atrasadas, para hoy o en 2 días que aún no se notifican hoy, agenda chequeo inmediato
        val pendientes = misiones.filter { !it.completada }
        val requiereAvisoHoy = pendientes.any { mision ->
            val dias = FechasMisionesHelper.diasHastaVencimiento(mision.fechaEntrega)
            dias != null && (dias < 0 || dias == 0 || dias == 2)
        }
        if (requiereAvisoHoy) {
            val chequeoRapido = OneTimeWorkRequestBuilder<MisionesRecordatorioWorker>()
                .setInitialDelay(12L, TimeUnit.SECONDS)
                .build()
            workManager.enqueueUniqueWork(
                TRABAJO_INMEDIATO,
                ExistingWorkPolicy.REPLACE,
                chequeoRapido
            )
        }
    }

    fun verificarAhoraSiPendiente(context: Context) {
        val appContext = context.applicationContext
        val uid = appContext.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
            .getString(CLAVE_UID_ACTIVO, "")
            .orEmpty()
        if (uid.isBlank()) return

        crearCanal(appContext)
        val chequeo = OneTimeWorkRequestBuilder<MisionesRecordatorioWorker>()
            .setInitialDelay(3L, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            TRABAJO_INMEDIATO,
            ExistingWorkPolicy.REPLACE,
            chequeo
        )
    }

    internal fun programarSiguienteAlertaExacta(context: Context, misiones: List<Item>) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val ahoraMs = System.currentTimeMillis()

        val tiemposFuturos = misiones
            .filter { !it.completada }
            .flatMap { mision ->
                val fechaMs = FechasMisionesHelper.parsearFechaAMedianocheMs(mision.fechaEntrega)
                    ?: return@flatMap emptyList()
                listOf(
                    FechasMisionesHelper.construirHoraObjetivoMs(fechaMs, desplazarDias = -2, horaDia = 9),
                    FechasMisionesHelper.construirHoraObjetivoMs(fechaMs, desplazarDias = 0, horaDia = 9),
                    FechasMisionesHelper.construirHoraObjetivoMs(fechaMs, desplazarDias = 1, horaDia = 9)
                )
            }
            .filter { it > ahoraMs }

        val proximoMs = tiemposFuturos.minOrNull()
        if (proximoMs != null) {
            val demoraMs = (proximoMs - ahoraMs).coerceAtLeast(15_000L)
            val solicitud = OneTimeWorkRequestBuilder<MisionesRecordatorioWorker>()
                .setInitialDelay(demoraMs, TimeUnit.MILLISECONDS)
                .build()
            workManager.enqueueUniqueWork(
                TRABAJO_PROXIMO,
                ExistingWorkPolicy.REPLACE,
                solicitud
            )
        } else {
            workManager.cancelUniqueWork(TRABAJO_PROXIMO)
        }
    }

    fun cancelarRecordatorios(context: Context) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
            .edit()
            .remove(CLAVE_UID_ACTIVO)
            .apply()

        val workManager = WorkManager.getInstance(appContext)
        workManager.cancelUniqueWork(TRABAJO_PERIODICO)
        workManager.cancelUniqueWork(TRABAJO_PROXIMO)
        workManager.cancelUniqueWork(TRABAJO_INMEDIATO)
    }
}

class MisionesRecordatorioWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val NOTIF_ID_ATRASADAS = 3001
        private const val NOTIF_ID_HOY = 3002
        private const val NOTIF_ID_DOS_DIAS = 3003
    }

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(
            NotificacionesLoreScheduler.PREFS_NOTIF,
            Context.MODE_PRIVATE
        )
        val uid = prefs.getString(NotificacionesLoreScheduler.CLAVE_UID_ACTIVO, "").orEmpty()
        if (uid.isBlank()) return Result.success()

        NotificacionesLoreScheduler.crearCanal(applicationContext)

        val misiones = runCatching {
            AppDatabase.getDatabase(applicationContext).itemDao().obtenerTodasUnaVez(uid)
        }.getOrElse { return Result.retry() }

        val pendientes = misiones.filter { !it.completada }
        val atrasadas = mutableListOf<Item>()
        val vencenHoy = mutableListOf<Item>()
        val enDosDias = mutableListOf<Item>()

        pendientes.forEach { mision ->
            val dias = FechasMisionesHelper.diasHastaVencimiento(mision.fechaEntrega) ?: return@forEach
            when {
                dias < 0 -> atrasadas.add(mision)
                dias == 0 -> vencenHoy.add(mision)
                dias == 2 -> enDosDias.add(mision)
            }
        }

        if (tienePermisoNotificaciones()) {
            val hoyClave = FechasMisionesHelper.claveHoy()

            if (atrasadas.isNotEmpty()) {
                enviarSiNoNotificadoHoy(
                    prefs = prefs,
                    claveRegistro = "enviado_${uid}_atraso_$hoyClave",
                    firma = atrasadas.map { it.id }.sorted().joinToString(","),
                    notificationId = NOTIF_ID_ATRASADAS,
                    titulo = if (atrasadas.size == 1) {
                        "Tienes 1 misión atrasada"
                    } else {
                        "Tienes ${atrasadas.size} misiones atrasadas"
                    },
                    cuerpo = resumirMisiones(atrasadas, "Pendiente fuera de plazo")
                )
            }

            if (vencenHoy.isNotEmpty()) {
                enviarSiNoNotificadoHoy(
                    prefs = prefs,
                    claveRegistro = "enviado_${uid}_hoy_$hoyClave",
                    firma = vencenHoy.map { it.id }.sorted().joinToString(","),
                    notificationId = NOTIF_ID_HOY,
                    titulo = if (vencenHoy.size == 1) {
                        "Hoy vence 1 misión"
                    } else {
                        "Hoy vencen ${vencenHoy.size} misiones"
                    },
                    cuerpo = resumirMisiones(vencenHoy, "Fecha límite hoy")
                )
            }

            if (enDosDias.isNotEmpty()) {
                enviarSiNoNotificadoHoy(
                    prefs = prefs,
                    claveRegistro = "enviado_${uid}_2dias_$hoyClave",
                    firma = enDosDias.map { it.id }.sorted().joinToString(","),
                    notificationId = NOTIF_ID_DOS_DIAS,
                    titulo = if (enDosDias.size == 1) {
                        "Faltan 2 días para 1 misión"
                    } else {
                        "Faltan 2 días para ${enDosDias.size} misiones"
                    },
                    cuerpo = resumirMisiones(enDosDias, "Próxima entrega en 2 días")
                )
            }
        }

        // Deja programada la próxima fecha futura automáticamente
        NotificacionesLoreScheduler.programarSiguienteAlertaExacta(applicationContext, misiones)
        return Result.success()
    }

    private fun tienePermisoNotificaciones(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun resumirMisiones(lista: List<Item>, respaldo: String): String {
        val nombres = lista.take(2).joinToString(" · ") { it.titulo.trim() }
        val extra = if (lista.size > 2) " y ${lista.size - 2} más" else ""
        return if (nombres.isNotBlank()) "$nombres$extra" else respaldo
    }

    private fun enviarSiNoNotificadoHoy(
        prefs: android.content.SharedPreferences,
        claveRegistro: String,
        firma: String,
        notificationId: Int,
        titulo: String,
        cuerpo: String
    ) {
        if (prefs.getString(claveRegistro, null) == firma) return

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(
            applicationContext,
            NotificacionesLoreScheduler.CANAL_ID
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notificacion)
            prefs.edit().putString(claveRegistro, firma).apply()
        }
    }
}