package com.jaanfg.lore.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class PresenciaEstudioVivo(
    val uid: String = "",
    val nombreVisible: String = "",
    val iniciales: String = "L",
    val asignatura: String = "",
    val tituloBloque: String = "",
    val activo: Boolean = false,
    val iniciadoEn: Long = 0L,
    val expiraEn: Long = 0L
)

class PresenciaEstudioRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun coleccion() = firestore.collection("presencia_estudio")

    fun observarEstudiantesEnVivo(): Flow<List<PresenciaEstudioVivo>> = callbackFlow {
        val listener = coleccion()
            .whereEqualTo("activo", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val ahora = System.currentTimeMillis()
                val activos = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PresenciaEstudioVivo::class.java)?.copy(uid = doc.id)
                }?.filter { it.expiraEn > ahora }
                    ?.sortedByDescending { it.iniciadoEn }
                    .orEmpty()
                trySend(activos)
            }

        awaitClose { listener.remove() }
    }

    suspend fun publicarPresenciaActiva(
        uid: String,
        nombreVisible: String,
        iniciales: String,
        asignatura: String,
        tituloBloque: String,
        duracionSegundos: Int
    ) {
        if (uid.isBlank()) return
        val ahora = System.currentTimeMillis()
        val registro = PresenciaEstudioVivo(
            uid = uid,
            nombreVisible = nombreVisible.ifBlank { "Aventurero" },
            iniciales = iniciales.ifBlank { "L" },
            asignatura = asignatura.ifBlank { "Enfoque libre" },
            tituloBloque = tituloBloque,
            activo = true,
            iniciadoEn = ahora,
            expiraEn = ahora + (duracionSegundos * 1000L) + 60_000L
        )
        runCatching { coleccion().document(uid).set(registro).await() }
    }

    suspend fun desactivarPresencia(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            coleccion().document(uid).update(
                mapOf(
                    "activo" to false,
                    "expiraEn" to System.currentTimeMillis()
                )
            ).await()
        }
    }
}