package com.javierrfg.lore.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.javierrfg.lore.model.EstadoTablero
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TableroRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun documentoEstadoTablero(uid: String) =
        firestore.collection("usuarios")
            .document(uid)
            .collection("tablero")
            .document("estado")

    fun observarEstadoTablero(uid: String): Flow<Result<EstadoTablero>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(Result.success(EstadoTablero()))
            close()
            return@callbackFlow
        }

        val listener = documentoEstadoTablero(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(
                    Result.failure(
                        Exception("No se pudo sincronizar el tablero: ${error.localizedMessage ?: "error de red"}")
                    )
                )
                return@addSnapshotListener
            }

            val estado = if (snapshot != null && snapshot.exists()) {
                snapshot.toObject(EstadoTablero::class.java)?.copy(uidUsuario = uid)
                    ?: EstadoTablero(uidUsuario = uid)
            } else {
                EstadoTablero(uidUsuario = uid)
            }

            trySend(Result.success(estado))
        }

        awaitClose { listener.remove() }
    }

    suspend fun guardarEstadoTablero(uid: String, estado: EstadoTablero): Result<Unit> {
        if (uid.isBlank()) {
            return Result.failure(Exception("Sesión no iniciada para guardar el tablero."))
        }

        return try {
            val estadoConFecha = estado.copy(
                uidUsuario = uid,
                ultimaActualizacion = System.currentTimeMillis()
            )
            documentoEstadoTablero(uid).set(estadoConFecha).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                Exception("No se pudo guardar el avance en la nube: ${e.localizedMessage ?: "sin conexión"}")
            )
        }
    }
}