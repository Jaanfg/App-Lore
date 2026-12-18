package com.javierrfg.lore.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.javierrfg.lore.data.location.ProveedorUbicacionGps
import com.javierrfg.lore.data.location.ResultadoUbicacion
import com.javierrfg.lore.data.remote.OpenLibraryApi
import com.javierrfg.lore.data.remote.OpenLibraryClient
import com.javierrfg.lore.model.CronicaGrimorio
import com.javierrfg.lore.model.LibroReferencia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException

class GrimorioRepository(
    private val proveedorUbicacion: ProveedorUbicacionGps,
    private val api: OpenLibraryApi = OpenLibraryClient.api,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun coleccionCronicas(uid: String) =
        firestore.collection("usuarios").document(uid).collection("cronicas")

    // CONSUMO DE API EXTERNA (Open Library)

    suspend fun buscarLibrosEnApi(
        consulta: String,
        soloLeibles: Boolean = false
    ): Result<List<LibroReferencia>> {
        val termino = consulta.trim()
        if (termino.isBlank()) {
            return Result.success(emptyList())
        }

        return withContext(Dispatchers.IO) {
            try {
                val respuesta = api.buscarLibros(
                    consulta = termino,
                    limite = if (soloLeibles) 25 else 15,
                    modo = if (soloLeibles) "ebooks" else null
                )
                val librosMapeados = respuesta.documentos.mapNotNull { doc ->
                    val tituloLimpio = doc.title?.trim().orEmpty()
                    if (tituloLimpio.isBlank()) {
                        null
                    } else {
                        LibroReferencia(
                            claveApi = doc.key.orEmpty(),
                            titulo = tituloLimpio,
                            autor = doc.authorName?.firstOrNull()?.trim() ?: "Autor desconocido",
                            anioPublicacion = doc.firstPublishYear,
                            coverId = doc.coverId,
                            iaId = doc.ia?.firstOrNull()?.trim().orEmpty(),
                            accesoEbook = doc.ebookAccess?.trim().orEmpty()
                        )
                    }
                }

                val librosFinales = if (soloLeibles) {
                    librosMapeados
                        .filter { it.tieneLecturaOnline }
                        .sortedByDescending { it.esLecturaLibre }
                } else {
                    librosMapeados
                }

                Result.success(librosFinales)
            } catch (e: IOException) {
                Result.failure(
                    Exception("Sin conexión a internet. Revisa tu red e intenta nuevamente.")
                )
            } catch (e: Exception) {
                Result.failure(
                    Exception("No se pudo consultar la biblioteca externa. Intenta de nuevo.")
                )
            }
        }
    }

    // HARDWARE GPS + GEOCODER

    fun tienePermisoUbicacion(): Boolean = proveedorUbicacion.tienePermisoUbicacion()

    suspend fun capturarUbicacionActual(incluirNombreLugar: Boolean = true): ResultadoUbicacion =
        proveedorUbicacion.obtenerUbicacionActual(incluirNombreLugar = incluirNombreLugar)

    // CLOUD FIRESTORE (CRUD completo por usuario)

    fun observarCronicas(uid: String): Flow<Result<List<CronicaGrimorio>>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }

        val listener = coleccionCronicas(uid)
            .orderBy("fechaActualizacion", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Result.failure(
                            Exception("No se pudieron cargar tus crónicas: ${error.localizedMessage ?: "error de acceso"}")
                        )
                    )
                    return@addSnapshotListener
                }

                val lista = snapshot?.documents?.mapNotNull { documento ->
                    documento.toObject(CronicaGrimorio::class.java)?.copy(id = documento.id)
                }.orEmpty()

                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    suspend fun crearCronica(uid: String, cronica: CronicaGrimorio): Result<String> {
        if (uid.isBlank()) {
            return Result.failure(Exception("Debes iniciar sesión para guardar en la nube."))
        }

        return try {
            val ahora = System.currentTimeMillis()
            val documentoNuevo = coleccionCronicas(uid).document()
            val registroCompleto = cronica.copy(
                id = documentoNuevo.id,
                uidUsuario = uid,
                fechaCreacion = ahora,
                fechaActualizacion = ahora
            )
            documentoNuevo.set(registroCompleto).await()
            Result.success(documentoNuevo.id)
        } catch (e: Exception) {
            Result.failure(
                Exception("No se pudo guardar la crónica en la nube: ${e.localizedMessage ?: "sin conexión"}")
            )
        }
    }

    suspend fun actualizarCronica(uid: String, cronica: CronicaGrimorio): Result<Unit> {
        if (uid.isBlank() || cronica.id.isBlank()) {
            return Result.failure(Exception("No se encontró el identificador de la crónica."))
        }

        return try {
            val ahora = System.currentTimeMillis()
            val registroActualizado = cronica.copy(
                uidUsuario = uid,
                fechaCreacion = if (cronica.fechaCreacion > 0L) cronica.fechaCreacion else ahora,
                fechaActualizacion = ahora
            )
            coleccionCronicas(uid)
                .document(cronica.id)
                .set(registroActualizado)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                Exception("No se pudo actualizar la crónica: ${e.localizedMessage ?: "intenta nuevamente"}")
            )
        }
    }

    suspend fun actualizarProgresoLectura(
        uid: String,
        cronicaId: String,
        progresoActual: Int,
        progresoTotal: Int
    ): Result<Unit> {
        if (uid.isBlank() || cronicaId.isBlank()) return Result.success(Unit)
        return try {
            val datos = mapOf(
                "progresoLecturaActual" to progresoActual.coerceAtLeast(0),
                "progresoLecturaTotal" to progresoTotal.coerceAtLeast(0)
            )
            coleccionCronicas(uid)
                .document(cronicaId)
                .set(datos, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun eliminarCronica(uid: String, cronicaId: String): Result<Unit> {
        if (uid.isBlank() || cronicaId.isBlank()) {
            return Result.failure(Exception("No se pudo identificar el registro a eliminar."))
        }

        return try {
            coleccionCronicas(uid)
                .document(cronicaId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                Exception("No se pudo eliminar la crónica: ${e.localizedMessage ?: "intenta nuevamente"}")
            )
        }
    }
}