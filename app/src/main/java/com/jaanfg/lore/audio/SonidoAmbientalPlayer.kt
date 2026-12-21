package com.jaanfg.lore.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AmbienteEstudioLore(
    val tituloEs: String,
    val tituloEn: String
) {
    SILENCIO("Sin ambiente", "Off"),
    LLUVIA("Lluvia suave", "Soft Rain"),
    BIBLIOTECA("Biblioteca", "Library Focus")
}

object SonidoAmbientalPlayer {

    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _ambienteActivo = MutableStateFlow(AmbienteEstudioLore.SILENCIO)
    val ambienteActivo: StateFlow<AmbienteEstudioLore> = _ambienteActivo.asStateFlow()

    private var reproduccionJob: Job? = null

    fun seleccionarAmbiente(ambiente: AmbienteEstudioLore) {
        if (_ambienteActivo.value == ambiente && reproduccionJob?.isActive == true) {
            return
        }
        detener()
        if (ambiente == AmbienteEstudioLore.SILENCIO) return

        _ambienteActivo.value = ambiente
        reproduccionJob = scope.launch {
            reproducirBucleProcedural(ambiente)
        }
    }

    fun detener() {
        reproduccionJob?.cancel()
        reproduccionJob = null
        _ambienteActivo.value = AmbienteEstudioLore.SILENCIO
    }

    private fun reproducirBucleProcedural(ambiente: AmbienteEstudioLore) {
        val minBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val muestras = ShortArray(minBuffer / 2)
        val rng = Random(System.nanoTime())
        var estadoFiltro1 = 0f
        var estadoFiltro2 = 0f

        try {
            audioTrack.play()
            while (scope.isActive && _ambienteActivo.value == ambiente) {
                when (ambiente) {
                    AmbienteEstudioLore.LLUVIA -> {
                        // Rosa filtrado suave que emula lluvia constante
                        for (i in muestras.indices) {
                            val blanco = rng.nextFloat() * 2f - 1f
                            estadoFiltro1 = 0.88f * estadoFiltro1 + 0.12f * blanco
                            estadoFiltro2 = 0.65f * estadoFiltro2 + 0.35f * estadoFiltro1
                            val valor = (estadoFiltro2 * 0.28f).coerceIn(-1f, 1f)
                            muestras[i] = (valor * Short.MAX_VALUE).toInt().toShort()
                        }
                    }

                    AmbienteEstudioLore.BIBLIOTECA -> {
                        // Marrón cálido y profundo tipo sala de biblioteca silenciosa
                        for (i in muestras.indices) {
                            val blanco = rng.nextFloat() * 2f - 1f
                            estadoFiltro1 = (estadoFiltro1 + 0.025f * blanco).coerceIn(-1f, 1f)
                            estadoFiltro1 *= 0.992f
                            val valor = (estadoFiltro1 * 0.35f).coerceIn(-1f, 1f)
                            muestras[i] = (valor * Short.MAX_VALUE).toInt().toShort()
                        }
                    }

                    AmbienteEstudioLore.SILENCIO -> break
                }
                audioTrack.write(muestras, 0, muestras.size)
            }
        } catch (_: Throwable) {
            // Silencioso si el audio es interrumpido por el sistema
        } finally {
            runCatching {
                audioTrack.stop()
                audioTrack.release()
            }
        }
    }
}