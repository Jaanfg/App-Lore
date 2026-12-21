package com.jaanfg.lore.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.jaanfg.lore.model.JefeMundialEstado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReinoSaberRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    companion object {
        private const val COLECCION_EVENTOS = "eventos_globales"
        private const val URL_TOQUE_RACHA = "https://lore-push-api.vercel.app/api/toque-racha"
        private val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")

        private val CATALOGO_JEFES_MUNDIALES = listOf(
            "Leviatán de la Distracción" to "Guardián de las Horas Perdidas",
            "Titán del Examen Global" to "Soberano del Fin de Semana",
            "Hidra de las Entregas" to "Bestia de Múltiples Ramos",
            "Archidemonio del Sueño" to "Señor de la Noche en Vela"
        )

        fun obtenerIdSemanaActual(): String {
            val hoy = LocalDate.now(ZONA_CHILE)
            val wf = WeekFields.ISO
            val semana = hoy.get(wf.weekOfWeekBasedYear())
            val anio = hoy.get(wf.weekBasedYear())
            return String.format(Locale.US, "jefe_mundial_%04d_W%02d", anio, semana)
        }

        fun crearJefeInicialParaSemana(idSemana: String): JefeMundialEstado {
            val idx = kotlin.math.abs(idSemana.hashCode()) % CATALOGO_JEFES_MUNDIALES.size
            val (nombre, titulo) = CATALOGO_JEFES_MUNDIALES[idx]
            return JefeMundialEstado(
                idSemana = idSemana,
                nombre = nombre,
                titulo = titulo,
                vidaMaxima = 5000,
                vidaActual = 5000,
                ataquesTotales = 0,
                actualizadoEn = System.currentTimeMillis()
            )
        }
    }

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun observarJefeMundial(): Flow<Result<JefeMundialEstado>> = callbackFlow {
        val idSemana = obtenerIdSemanaActual()
        val docRef = firestore.collection(COLECCION_EVENTOS).document(idSemana)

        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(Exception("No se pudo conectar con el Jefe Mundial.")))
                return@addSnapshotListener
            }

            if (snapshot == null || !snapshot.exists()) {
                val inicial = crearJefeInicialParaSemana(idSemana)
                docRef.set(inicial)
                trySend(Result.success(inicial))
            } else {
                val estado = snapshot.toObject(JefeMundialEstado::class.java)
                    ?.copy(idSemana = idSemana)
                    ?: crearJefeInicialParaSemana(idSemana)
                trySend(Result.success(estado))
            }
        }

        awaitClose { listener.remove() }
    }

    suspend fun atacarJefeMundial(
        uid: String,
        nombreVisible: String,
        dano: Int
    ): Result<JefeMundialEstado> = withContext(Dispatchers.IO) {
        try {
            val idSemana = obtenerIdSemanaActual()
            val docRef = firestore.collection(COLECCION_EVENTOS).document(idSemana)

            val resultado = firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                val actual = if (snap.exists()) {
                    snap.toObject(JefeMundialEstado::class.java)?.copy(idSemana = idSemana)
                        ?: crearJefeInicialParaSemana(idSemana)
                } else {
                    crearJefeInicialParaSemana(idSemana)
                }

                if (actual.vidaActual <= 0) {
                    return@runTransaction actual
                }

                val nuevaVida = (actual.vidaActual - dano).coerceAtLeast(0)
                val nuevoMapaDano = actual.danoPorUsuario.toMutableMap().apply {
                    this[uid] = (this[uid] ?: 0) + dano
                }
                val nuevoMapaNombres = actual.nombresParticipantes.toMutableMap().apply {
                    this[uid] = nombreVisible.ifBlank { "Aventurero" }
                }

                val actualizado = actual.copy(
                    vidaActual = nuevaVida,
                    ataquesTotales = actual.ataquesTotales + 1,
                    danoPorUsuario = nuevoMapaDano,
                    nombresParticipantes = nuevoMapaNombres,
                    actualizadoEn = System.currentTimeMillis()
                )
                tx.set(docRef, actualizado)
                actualizado
            }.await()

            Result.success(resultado)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo registrar tu ataque."))
        }
    }

    suspend fun marcarRecompensaJefeReclamada(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val idSemana = obtenerIdSemanaActual()
            val docRef = firestore.collection(COLECCION_EVENTOS).document(idSemana)

            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                val actual = snap.toObject(JefeMundialEstado::class.java) ?: return@runTransaction
                if (actual.vidaActual > 0) return@runTransaction
                if (uid in actual.recompensasReclamadasUids) return@runTransaction

                val nuevaLista = actual.recompensasReclamadasUids + uid
                tx.update(docRef, "recompensasReclamadasUids", nuevaLista)
            }.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo reclamar el botín del Jefe Mundial."))
        }
    }

    suspend fun enviarToqueRachaFcm(
        paraUid: String,
        nombreEmisor: String,
        rachaAmigo: Int
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val idToken = runCatching {
                FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
            }.getOrNull().orEmpty()

            if (idToken.isBlank()) {
                return@withContext Result.success(false)
            }

            val payload = JsonObject().apply {
                addProperty("paraUid", paraUid)
                addProperty("nombreEmisor", nombreEmisor)
                addProperty("rachaAmigo", rachaAmigo)
            }

            val request = Request.Builder()
                .url(URL_TOQUE_RACHA)
                .post(gson.toJson(payload).toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer $idToken")
                .build()

            httpClient.newCall(request).execute().use { response ->
                Result.success(response.isSuccessful)
            }
        } catch (_: Exception) {
            Result.success(false)
        }
    }
}