package com.jaanfg.lore.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.jaanfg.lore.model.AsignaturaLore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AsignaturasRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun coleccionAsignaturas(uid: String) =
        firestore.collection("usuarios").document(uid).collection("asignaturas")

    fun observarAsignaturas(uid: String): Flow<Result<List<AsignaturaLore>>> = callbackFlow {
        val listener = coleccionAsignaturas(uid)
            .orderBy("actualizadoEn", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("No se pudieron cargar tus asignaturas.")))
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(AsignaturaLore::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    suspend fun crearAsignatura(uid: String, asignatura: AsignaturaLore): Result<String> {
        return try {
            val ahora = System.currentTimeMillis()
            val docRef = coleccionAsignaturas(uid).document()
            val registro = asignatura.copy(
                id = docRef.id,
                uidUsuario = uid,
                creadoEn = if (asignatura.creadoEn > 0L) asignatura.creadoEn else ahora,
                actualizadoEn = ahora
            )
            docRef.set(registro).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo guardar la asignatura."))
        }
    }

    suspend fun actualizarAsignatura(uid: String, asignatura: AsignaturaLore): Result<Unit> {
        return try {
            val ahora = System.currentTimeMillis()
            val registro = asignatura.copy(
                uidUsuario = uid,
                actualizadoEn = ahora
            )
            coleccionAsignaturas(uid).document(asignatura.id).set(registro).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo actualizar la asignatura."))
        }
    }

    suspend fun eliminarAsignatura(uid: String, asignaturaId: String): Result<Unit> {
        return try {
            coleccionAsignaturas(uid).document(asignaturaId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo eliminar la asignatura."))
        }
    }
}