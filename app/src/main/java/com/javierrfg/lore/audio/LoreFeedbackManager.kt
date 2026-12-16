package com.javierrfg.lore.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.javierrfg.lore.model.PreferenciasLore

enum class EfectoSonidoLore(val nombreRecurso: String) {
    CLIC_BOTON("sfx_clic"),
    DADO_LANZAR("sfx_dado"),
    GOLPE_JEFE("sfx_golpe_jefe"),
    VICTORIA("sfx_victoria"),
    DERROTA("sfx_derrota"),
    COFRE_ABRIR("sfx_cofre"),
    SUBIR_NIVEL("sfx_nivel"),
    TROFEO("sfx_trofeo")
}

enum class PatronHapticoLore {
    LIGERO,
    IMPACTO,
    EXITO,
    ERROR
}

interface LoreFeedback {
    fun reproducirSonido(efecto: EfectoSonidoLore, volumen: Float = 0.85f)
    fun vibrar(patron: PatronHapticoLore)
    fun vibrarFinTemporizador()
    fun feedbackEvento(efecto: EfectoSonidoLore, patron: PatronHapticoLore, volumen: Float = 0.85f) {
        reproducirSonido(efecto, volumen)
        vibrar(patron)
    }
}

private object LoreFeedbackVacio : LoreFeedback {
    override fun reproducirSonido(efecto: EfectoSonidoLore, volumen: Float) = Unit
    override fun vibrar(patron: PatronHapticoLore) = Unit
    override fun vibrarFinTemporizador() = Unit
}

val LocalLoreFeedback = staticCompositionLocalOf<LoreFeedback> { LoreFeedbackVacio }

class LoreFeedbackManager(context: Context) : LoreFeedback {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val mapaSonidos = mutableMapOf<EfectoSonidoLore, Int>()
    private val sonidosCargados = mutableSetOf<Int>()

    @Volatile
    var sonidosActivos: Boolean = true

    @Volatile
    var vibracionActiva: Boolean = true

    @Volatile
    private var finTemporizadorHastaMs: Long = 0L

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                sonidosCargados.add(sampleId)
            }
        }
        precargarEfectosDesdeRaw()
    }

    @SuppressLint("DiscouragedApi")
    private fun precargarEfectosDesdeRaw() {
        EfectoSonidoLore.entries.forEach { efecto ->
            val resId = appContext.resources.getIdentifier(
                efecto.nombreRecurso,
                "raw",
                appContext.packageName
            )
            if (resId != 0) {
                val sampleId = soundPool.load(appContext, resId, 1)
                mapaSonidos[efecto] = sampleId
            }
        }
    }

    override fun reproducirSonido(efecto: EfectoSonidoLore, volumen: Float) {
        if (!sonidosActivos) return
        val volumenSeguro = volumen.coerceIn(0f, 1f)
        val sampleId = mapaSonidos[efecto]

        if (sampleId != null && sonidosCargados.contains(sampleId)) {
            soundPool.play(sampleId, volumenSeguro, volumenSeguro, 1, 0, 1.0f)
        } else {
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, volumenSeguro * 0.6f)
        }
    }

    @SuppressLint("MissingPermission")
    override fun vibrar(patron: PatronHapticoLore) {
        if (!vibracionActiva) return
        // Evita que un toque ligero interrumpa la vibración de fin de temporizador
        if (System.currentTimeMillis() < finTemporizadorHastaMs) return

        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val efecto = when (patron) {
                    PatronHapticoLore.LIGERO ->
                        VibrationEffect.createOneShot(20L, 90)
                    PatronHapticoLore.IMPACTO ->
                        VibrationEffect.createOneShot(45L, 180)
                    PatronHapticoLore.EXITO ->
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 35L, 55L, 55L),
                            intArrayOf(0, 140, 0, 220),
                            -1
                        )
                    PatronHapticoLore.ERROR ->
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 65L, 45L, 65L),
                            intArrayOf(0, 210, 0, 210),
                            -1
                        )
                }
                v.vibrate(efecto)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(
                    when (patron) {
                        PatronHapticoLore.LIGERO -> 20L
                        PatronHapticoLore.IMPACTO -> 45L
                        PatronHapticoLore.EXITO -> 80L
                        PatronHapticoLore.ERROR -> 120L
                    }
                )
            }
        } catch (_: SecurityException) {
        }
    }

    /**
     * Vibración de alarma garantizada al llegar un temporizador a 00:00.
     * Ignora intencionalmente el ajuste vibracionActiva de la app.
     */
    @SuppressLint("MissingPermission")
    override fun vibrarFinTemporizador() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        finTemporizadorHastaMs = System.currentTimeMillis() + 1700L

        try {
            val tiempos = longArrayOf(0L, 350L, 180L, 350L, 180L, 500L)
            val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
            val efecto = VibrationEffect.createWaveform(tiempos, amplitudes, -1)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val atributos = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                v.vibrate(efecto, atributos)
            } else {
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                v.vibrate(efecto, audioAttrs)
            }
        } catch (_: SecurityException) {
        }
    }

    fun liberar() {
        mapaSonidos.clear()
        sonidosCargados.clear()
        soundPool.release()
    }
}

@Composable
fun rememberLoreFeedbackManager(preferencias: PreferenciasLore): LoreFeedbackManager {
    val context = LocalContext.current
    val manager = remember(context.applicationContext) {
        LoreFeedbackManager(context.applicationContext)
    }

    SideEffect {
        manager.sonidosActivos = preferencias.sonidosActivos
        manager.vibracionActiva = preferencias.vibracionActiva
    }

    DisposableEffect(manager) {
        onDispose {
            manager.liberar()
        }
    }

    return manager
}