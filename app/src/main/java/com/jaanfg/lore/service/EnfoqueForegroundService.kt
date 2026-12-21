package com.jaanfg.lore.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.jaanfg.lore.util.ModoEscudoRealHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class EstadoServicioEnfoque(
    val activo: Boolean = false,
    val titulo: String = "",
    val asignatura: String = "",
    val segundosTotales: Int = 0,
    val segundosRestantes: Int = 0,
    val escudoRealActivo: Boolean = false,
    val esPartyRaid: Boolean = false,
    val companeroRaid: String = "",
    val completadoId: Long = 0L,
    val minutosCompletadosUltimo: Int = 0,
    val ultimoFuePartyRaid: Boolean = false
) {
    val progreso: Float
        get() = if (segundosTotales > 0) {
            ((segundosTotales - segundosRestantes).toFloat() / segundosTotales.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

class EnfoqueForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var conteoJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACCION_DETENER -> {
                detenerSesion(completada = false)
                return START_NOT_STICKY
            }

            ACCION_INICIAR -> {
                val titulo = intent.getStringExtra(EXTRA_TITULO).orEmpty().ifBlank { "Sesión de Enfoque" }
                val asignatura = intent.getStringExtra(EXTRA_ASIGNATURA).orEmpty()
                val duracionSeg = intent.getIntExtra(EXTRA_DURACION_SEG, 25 * 60).coerceAtLeast(10)
                val usarEscudoReal = intent.getBooleanExtra(EXTRA_ESCUDO_REAL, false)
                val esPartyRaid = intent.getBooleanExtra(EXTRA_PARTY_RAID, false)
                val companeroRaid = intent.getStringExtra(EXTRA_COMPANERO_RAID).orEmpty()

                iniciarSesion(
                    titulo = titulo,
                    asignatura = asignatura,
                    duracionSeg = duracionSeg,
                    usarEscudoReal = usarEscudoReal,
                    esPartyRaid = esPartyRaid,
                    companeroRaid = companeroRaid
                )
            }
        }
        return START_NOT_STICKY
    }

    private fun iniciarSesion(
        titulo: String,
        asignatura: String,
        duracionSeg: Int,
        usarEscudoReal: Boolean,
        esPartyRaid: Boolean,
        companeroRaid: String
    ) {
        conteoJob?.cancel()
        asegurarCanalNotificacion()

        val escudoActivado = if (usarEscudoReal) {
            ModoEscudoRealHelper.activarEscudoReal(this)
        } else {
            false
        }

        _estado.update {
            it.copy(
                activo = true,
                titulo = titulo,
                asignatura = asignatura,
                segundosTotales = duracionSeg,
                segundosRestantes = duracionSeg,
                escudoRealActivo = escudoActivado,
                esPartyRaid = esPartyRaid,
                companeroRaid = companeroRaid
            )
        }

        val notificacionInicial = construirNotificacion(
            titulo = titulo,
            asignatura = asignatura,
            segundosRestantes = duracionSeg,
            segundosTotales = duracionSeg,
            escudoRealActivo = escudoActivado,
            esPartyRaid = esPartyRaid,
            companeroRaid = companeroRaid
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notificacionInicial,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notificacionInicial)
        }

        val finMs = SystemClock.elapsedRealtime() + (duracionSeg * 1000L)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        conteoJob = scope.launch {
            var ultimoSegundo = duracionSeg
            while (true) {
                val restanteMs = finMs - SystemClock.elapsedRealtime()
                if (restanteMs <= 0L) break

                val restanteSeg = ((restanteMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                if (restanteSeg != ultimoSegundo) {
                    ultimoSegundo = restanteSeg
                    _estado.update { it.copy(segundosRestantes = restanteSeg) }
                    manager.notify(
                        NOTIFICATION_ID,
                        construirNotificacion(
                            titulo = titulo,
                            asignatura = asignatura,
                            segundosRestantes = restanteSeg,
                            segundosTotales = duracionSeg,
                            escudoRealActivo = escudoActivado,
                            esPartyRaid = esPartyRaid,
                            companeroRaid = companeroRaid
                        )
                    )
                }
                delay(minOf(300L, restanteMs))
            }

            detenerSesion(completada = true)
        }
    }

    private fun detenerSesion(completada: Boolean) {
        conteoJob?.cancel()
        conteoJob = null
        ModoEscudoRealHelper.desactivarEscudoSiCorresponde(this)

        val actual = _estado.value
        val minutosCompletados = (actual.segundosTotales / 60).coerceAtLeast(1)

        _estado.update {
            it.copy(
                activo = false,
                segundosRestantes = 0,
                escudoRealActivo = false,
                completadoId = if (completada) System.currentTimeMillis() else it.completadoId,
                minutosCompletadosUltimo = if (completada) minutosCompletados else it.minutosCompletadosUltimo,
                ultimoFuePartyRaid = if (completada) actual.esPartyRaid else it.ultimoFuePartyRaid
            )
        }

        if (completada) {
            mostrarAvisoFinalizado(actual.titulo, actual.esPartyRaid)
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun construirNotificacion(
        titulo: String,
        asignatura: String,
        segundosRestantes: Int,
        segundosTotales: Int,
        escudoRealActivo: Boolean,
        esPartyRaid: Boolean,
        companeroRaid: String
    ): Notification {
        val tiempoTexto = String.format(Locale.US, "%02d:%02d", segundosRestantes / 60, segundosRestantes % 60)
        val transcurridos = (segundosTotales - segundosRestantes).coerceIn(0, segundosTotales)

        val encabezado = when {
            esPartyRaid && companeroRaid.isNotBlank() -> "⚔️ Party Raid con $companeroRaid · $tiempoTexto"
            escudoRealActivo -> "🛡️ Escudo Real activo · $tiempoTexto"
            else -> "⏳ Enfoque Lore · $tiempoTexto"
        }

        val detalle = listOf(
            titulo,
            asignatura.takeIf { it.isNotBlank() }
        ).filterNotNull().joinToString(" · ")

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                100,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val stopIntent = Intent(this, EnfoqueForegroundService::class.java).apply {
            action = ACCION_DETENER
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CANAL_LIVE_ENFOQUE)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle(encabezado)
            .setContentText(detalle)
            .setProgress(segundosTotales.coerceAtLeast(1), transcurridos, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Detener", stopPendingIntent)
            .apply { if (contentPendingIntent != null) setContentIntent(contentPendingIntent) }
            .build()
    }

    private fun mostrarAvisoFinalizado(titulo: String, esPartyRaid: Boolean) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificacion = NotificationCompat.Builder(this, CANAL_LIVE_FIN)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle(if (esPartyRaid) "⚔️ ¡Party Raid completada!" else "✅ ¡Bloque de enfoque completado!")
            .setContentText("Terminaste \"$titulo\". Abre Lore para ver tu recompensa.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        runCatching { manager.notify(NOTIFICATION_FIN_ID, notificacion) }
    }

    private fun asegurarCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val canalLive = NotificationChannel(
                CANAL_LIVE_ENFOQUE,
                "Enfoque en Vivo (Pantalla de Bloqueo)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el progreso de tu sesión de estudio en pantalla de bloqueo."
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val canalFin = NotificationChannel(
                CANAL_LIVE_FIN,
                "Fin de Sesión de Enfoque",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa cuando termina tu bloque de estudio."
            }
            manager.createNotificationChannel(canalLive)
            manager.createNotificationChannel(canalFin)
        }
    }

    override fun onDestroy() {
        conteoJob?.cancel()
        ModoEscudoRealHelper.desactivarEscudoSiCorresponde(this)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CANAL_LIVE_ENFOQUE = "lore_live_enfoque_v1"
        private const val CANAL_LIVE_FIN = "lore_live_enfoque_fin_v1"
        private const val NOTIFICATION_ID = 5201
        private const val NOTIFICATION_FIN_ID = 5202

        private const val ACCION_INICIAR = "com.jaanfg.lore.action.INICIAR_ENFOQUE_LIVE"
        private const val ACCION_DETENER = "com.jaanfg.lore.action.DETENER_ENFOQUE_LIVE"

        private const val EXTRA_TITULO = "extra_titulo"
        private const val EXTRA_ASIGNATURA = "extra_asignatura"
        private const val EXTRA_DURACION_SEG = "extra_duracion_seg"
        private const val EXTRA_ESCUDO_REAL = "extra_escudo_real"
        private const val EXTRA_PARTY_RAID = "extra_party_raid"
        private const val EXTRA_COMPANERO_RAID = "extra_companero_raid"

        private val _estado = MutableStateFlow(EstadoServicioEnfoque())
        val estado: StateFlow<EstadoServicioEnfoque> = _estado.asStateFlow()

        fun iniciar(
            context: Context,
            titulo: String,
            asignatura: String,
            duracionSegundos: Int,
            usarEscudoReal: Boolean,
            esPartyRaid: Boolean = false,
            companeroRaid: String = ""
        ) {
            val intent = Intent(context, EnfoqueForegroundService::class.java).apply {
                action = ACCION_INICIAR
                putExtra(EXTRA_TITULO, titulo)
                putExtra(EXTRA_ASIGNATURA, asignatura)
                putExtra(EXTRA_DURACION_SEG, duracionSegundos)
                putExtra(EXTRA_ESCUDO_REAL, usarEscudoReal)
                putExtra(EXTRA_PARTY_RAID, esPartyRaid)
                putExtra(EXTRA_COMPANERO_RAID, companeroRaid)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun detener(context: Context) {
            val intent = Intent(context, EnfoqueForegroundService::class.java).apply {
                action = ACCION_DETENER
            }
            runCatching { context.startService(intent) }
        }
    }
}