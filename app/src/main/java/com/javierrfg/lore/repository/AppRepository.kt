package com.javierrfg.lore.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.data.ItemDao
import com.javierrfg.lore.data.ProgresoUsuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class RespaldoAcademicoNube(
    val progreso: ProgresoUsuario? = null,
    val misiones: List<Item> = emptyList()
)

class AppRepository(
    private val itemDao: ItemDao,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    companion object {
        private const val COLECCION_PRIVADOS = "usuarios_privados"
        private const val SUBCOLECCION_MISIONES = "misiones"
        private const val CAMPO_PROGRESO = "progresoAcademico"
        private const val TIMEOUT_DESCARGA_MS = 4500L
    }

    fun obtenerMisionesPorUsuario(userId: String): Flow<List<Item>> {
        return itemDao.obtenerTodasPorUsuario(userId)
    }

    suspend fun obtenerMisionesLocalesUnaVez(userId: String): List<Item> {
        return itemDao.obtenerTodasUnaVez(userId)
    }

    suspend fun obtenerMisionPorId(id: Int): Item? {
        return itemDao.obtenerPorId(id)
    }

    suspend fun insertarMision(item: Item) {
        val nuevoId = itemDao.insertar(item).toInt()
        val itemConId = if (item.id == 0 && nuevoId > 0) item.copy(id = nuevoId) else item
        respaldarMisionEnNube(itemConId)
    }

    suspend fun actualizarMision(item: Item) {
        itemDao.actualizar(item)
        respaldarMisionEnNube(item)
    }

    suspend fun eliminarMision(item: Item) {
        itemDao.eliminar(item)
        eliminarMisionEnNube(item.userId, item.id)
    }

    suspend fun restaurarMisionesLocales(items: List<Item>) {
        if (items.isEmpty()) return
        itemDao.insertarVarias(items)
    }

    suspend fun eliminarDatosLocalesUsuario(userId: String) {
        if (userId.isBlank()) return
        itemDao.eliminarMisionesDeUsuario(userId)
        itemDao.eliminarProgresoDeUsuario(userId)
    }

    fun observarProgreso(userId: String): Flow<ProgresoUsuario?> {
        return itemDao.observarProgreso(userId)
    }

    suspend fun obtenerProgresoActual(userId: String): ProgresoUsuario {
        return itemDao.obtenerProgresoActual(userId) ?: ProgresoUsuario(userId = userId)
    }

    suspend fun obtenerProgresoSiExiste(userId: String): ProgresoUsuario? {
        return itemDao.obtenerProgresoActual(userId)
    }

    suspend fun guardarProgreso(progreso: ProgresoUsuario) {
        itemDao.guardarProgreso(progreso)
        respaldarProgresoEnNube(progreso)
    }

    suspend fun guardarProgresoSoloLocal(progreso: ProgresoUsuario) {
        itemDao.guardarProgreso(progreso)
    }

    suspend fun descargarRespaldoNube(uid: String): RespaldoAcademicoNube? {
        if (uid.isBlank()) return null
        return withTimeoutOrNull(TIMEOUT_DESCARGA_MS) {
            runCatching {
                val docUsuario = firestore.collection(COLECCION_PRIVADOS)
                    .document(uid)
                    .get()
                    .await()

                val progresoMap = docUsuario.get(CAMPO_PROGRESO) as? Map<*, *>
                val progresoNube = progresoMap?.let { map ->
                    ProgresoUsuario(
                        userId = uid,
                        monedas = (map["monedas"] as? Number)?.toInt() ?: 0,
                        llaves = (map["llaves"] as? Number)?.toInt() ?: 0,
                        xpExtra = (map["xpExtra"] as? Number)?.toInt() ?: 0,
                        cofresAbiertos = (map["cofresAbiertos"] as? Number)?.toInt() ?: 0,
                        escudosRacha = (map["escudosRacha"] as? Number)?.toInt() ?: 0,
                        tituloHeroe = (map["tituloHeroe"] as? String)
                            ?.takeIf { it.isNotBlank() }
                            ?: "Aprendiz del Código",
                        tutorialVisto = (map["tutorialVisto"] as? Boolean) ?: false,
                        tutorialCompletado = (map["tutorialCompletado"] as? Boolean) ?: false
                    )
                }

                val misionesSnapshot = firestore.collection(COLECCION_PRIVADOS)
                    .document(uid)
                    .collection(SUBCOLECCION_MISIONES)
                    .get()
                    .await()

                val misionesNube = misionesSnapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val idMision = (data["id"] as? Number)?.toInt()
                        ?: doc.id.toIntOrNull()
                        ?: return@mapNotNull null
                    Item(
                        id = idMision,
                        userId = uid,
                        titulo = data["titulo"] as? String ?: "",
                        asignatura = data["asignatura"] as? String ?: "",
                        dificultad = data["dificultad"] as? String ?: "Bronce",
                        recompensaXp = (data["recompensaXp"] as? Number)?.toInt() ?: 150,
                        descripcion = data["descripcion"] as? String ?: "",
                        fechaEntrega = data["fechaEntrega"] as? String ?: "",
                        completada = data["completada"] as? Boolean ?: false,
                        jefeDerrotado = data["jefeDerrotado"] as? Boolean ?: false,
                        xpOtorgada = (data["xpOtorgada"] as? Number)?.toInt() ?: 0,
                        fechaCompletada = data["fechaCompletada"] as? String ?: ""
                    )
                }

                RespaldoAcademicoNube(
                    progreso = progresoNube,
                    misiones = misionesNube
                )
            }.getOrNull()
        }
    }

    fun respaldarMisionesEnNube(items: List<Item>) {
        items.forEach { respaldarMisionEnNube(it) }
    }

    fun respaldarProgresoEnNube(progreso: ProgresoUsuario) {
        if (progreso.userId.isBlank()) return
        val payload = mapOf(
            CAMPO_PROGRESO to mapOf(
                "monedas" to progreso.monedas,
                "llaves" to progreso.llaves,
                "xpExtra" to progreso.xpExtra,
                "cofresAbiertos" to progreso.cofresAbiertos,
                "escudosRacha" to progreso.escudosRacha,
                "tituloHeroe" to progreso.tituloHeroe,
                "tutorialVisto" to progreso.tutorialVisto,
                "tutorialCompletado" to progreso.tutorialCompletado,
                "actualizadoEn" to System.currentTimeMillis()
            )
        )
        runCatching {
            firestore.collection(COLECCION_PRIVADOS)
                .document(progreso.userId)
                .set(payload, SetOptions.merge())
        }
    }

    private fun respaldarMisionEnNube(item: Item) {
        if (item.userId.isBlank() || item.id <= 0) return
        val payload = mapOf(
            "id" to item.id,
            "userId" to item.userId,
            "titulo" to item.titulo,
            "asignatura" to item.asignatura,
            "dificultad" to item.dificultad,
            "recompensaXp" to item.recompensaXp,
            "descripcion" to item.descripcion,
            "fechaEntrega" to item.fechaEntrega,
            "completada" to item.completada,
            "jefeDerrotado" to item.jefeDerrotado,
            "xpOtorgada" to item.xpOtorgada,
            "fechaCompletada" to item.fechaCompletada,
            "actualizadoEn" to System.currentTimeMillis()
        )
        runCatching {
            firestore.collection(COLECCION_PRIVADOS)
                .document(item.userId)
                .collection(SUBCOLECCION_MISIONES)
                .document(item.id.toString())
                .set(payload, SetOptions.merge())
        }
    }

    private fun eliminarMisionEnNube(userId: String, misionId: Int) {
        if (userId.isBlank() || misionId <= 0) return
        runCatching {
            firestore.collection(COLECCION_PRIVADOS)
                .document(userId)
                .collection(SUBCOLECCION_MISIONES)
                .document(misionId.toString())
                .delete()
        }
    }
}