package com.jaanfg.lore.repository

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.jaanfg.lore.data.location.ProveedorUbicacionGps
import com.jaanfg.lore.data.location.ResultadoUbicacion
import com.jaanfg.lore.data.remote.BibliotecaMultiFuenteClient
import com.jaanfg.lore.data.remote.OpenLibraryApi
import com.jaanfg.lore.data.remote.OpenLibraryClient
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.FiltroBibliografia
import com.jaanfg.lore.model.FuenteBibliografia
import com.jaanfg.lore.model.LibroReferencia
import com.jaanfg.lore.util.DocumentoImportadoGrimorio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

class GrimorioRepository(
    private val proveedorUbicacion: ProveedorUbicacionGps,
    private val api: OpenLibraryApi = OpenLibraryClient.api,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun coleccionCronicas(uid: String) =
        firestore.collection("usuarios").document(uid).collection("cronicas")

    // =========================================================================
    // CONSUMO MULTI-FUENTE (Google Books + OpenAlex + Gutendex + respaldo OL)
    // =========================================================================

    suspend fun buscarLibrosEnApi(
        consulta: String,
        soloLeibles: Boolean = false,
        filtro: FiltroBibliografia = FiltroBibliografia.TODO
    ): Result<List<LibroReferencia>> {
        val termino = consulta.trim()
        if (termino.isBlank()) {
            return Result.success(emptyList())
        }

        return withContext(Dispatchers.IO) {
            try {
                val combinados = coroutineScope {
                    when (filtro) {
                        FiltroBibliografia.TODO -> {
                            val dGoogle = async {
                                runCatching {
                                    BibliotecaMultiFuenteClient.buscarGoogleBooks(
                                        consulta = termino,
                                        limite = 8,
                                        soloEbooksLibres = soloLeibles
                                    )
                                }.getOrDefault(emptyList())
                            }
                            val dOpenAlex = async {
                                runCatching {
                                    BibliotecaMultiFuenteClient.buscarOpenAlex(
                                        consulta = termino,
                                        limite = 6,
                                        soloPdfAbierto = soloLeibles
                                    )
                                }.getOrDefault(emptyList())
                            }
                            val dGutendex = async {
                                runCatching {
                                    BibliotecaMultiFuenteClient.buscarGutendex(
                                        consulta = termino,
                                        limite = 6
                                    )
                                }.getOrDefault(emptyList())
                            }

                            var libros = dGoogle.await()
                            if (libros.size < 3) {
                                val respaldo = buscarRespaldoOpenLibrary(termino, soloLeibles, 6)
                                libros = libros + respaldo
                            }
                            val papers = dOpenAlex.await()
                            val epubs = dGutendex.await()

                            intercalarResultados(libros, papers, epubs)
                        }

                        FiltroBibliografia.LIBROS -> {
                            val gBooks = runCatching {
                                BibliotecaMultiFuenteClient.buscarGoogleBooks(
                                    consulta = termino,
                                    limite = 14,
                                    soloEbooksLibres = soloLeibles
                                )
                            }.getOrDefault(emptyList())

                            if (gBooks.size >= 4) {
                                gBooks
                            } else {
                                gBooks + buscarRespaldoOpenLibrary(termino, soloLeibles, 12)
                            }
                        }

                        FiltroBibliografia.PAPERS -> {
                            val papers = BibliotecaMultiFuenteClient.buscarOpenAlex(
                                consulta = termino,
                                limite = 16,
                                soloPdfAbierto = soloLeibles
                            )
                            if (soloLeibles) {
                                papers.sortedByDescending { it.tieneDescargaDirecta }
                            } else {
                                papers
                            }
                        }

                        FiltroBibliografia.EPUB_GRATIS -> {
                            val epubs = BibliotecaMultiFuenteClient.buscarGutendex(
                                consulta = termino,
                                limite = 16
                            )
                            epubs.filter { it.tieneDescargaDirecta }
                        }
                    }
                }

                val filtrados = if (soloLeibles) {
                    combinados
                        .filter { it.tieneDescargaDirecta || it.tieneLecturaOnline }
                        .sortedByDescending { it.tieneDescargaDirecta }
                } else {
                    combinados
                }

                val sinDuplicados = deduplicarPorTitulo(filtrados).take(18)
                Result.success(sinDuplicados)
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

    suspend fun descargarRecursoALector(
        context: Context,
        uid: String,
        libro: LibroReferencia,
        onProgreso: (Int) -> Unit = {}
    ): Result<DocumentoImportadoGrimorio> {
        return BibliotecaMultiFuenteClient.descargarEImportarALector(
            context = context,
            uid = uid,
            libro = libro,
            onProgreso = onProgreso
        )
    }

    private suspend fun buscarRespaldoOpenLibrary(
        termino: String,
        soloLeibles: Boolean,
        limite: Int
    ): List<LibroReferencia> {
        return runCatching {
            val respuesta = api.buscarLibros(
                consulta = termino,
                limite = limite,
                modo = if (soloLeibles) "ebooks" else null
            )
            respuesta.documentos.mapNotNull { doc ->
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
                        accesoEbook = doc.ebookAccess?.trim().orEmpty(),
                        fuente = FuenteBibliografia.OPEN_LIBRARY.clave
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun intercalarResultados(
        libros: List<LibroReferencia>,
        papers: List<LibroReferencia>,
        epubs: List<LibroReferencia>
    ): List<LibroReferencia> {
        val resultado = mutableListOf<LibroReferencia>()
        val maxLen = maxOf(libros.size, papers.size, epubs.size)
        for (i in 0 until maxLen) {
            if (i < libros.size) resultado.add(libros[i])
            if (i < papers.size) resultado.add(papers[i])
            if (i < epubs.size) resultado.add(epubs[i])
        }
        return resultado
    }

    private fun deduplicarPorTitulo(lista: List<LibroReferencia>): List<LibroReferencia> {
        val vistos = mutableSetOf<String>()
        return lista.filter { item ->
            val clave = "${item.titulo.trim().lowercase(Locale.ROOT)}_${item.fuente}"
            vistos.add(clave)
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