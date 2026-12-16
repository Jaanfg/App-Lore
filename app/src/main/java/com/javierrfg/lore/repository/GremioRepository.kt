package com.javierrfg.lore.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.javierrfg.lore.model.HazanaGremio
import com.javierrfg.lore.model.MensajeChatGremio
import com.javierrfg.lore.model.ResumenChatGremio
import com.javierrfg.lore.model.TipoHazana
import com.javierrfg.lore.model.UtilidadesChatGremio
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class GremioRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    companion object {
        private const val COLECCION_HAZANAS = "gremio_hazanas"
        private const val COLECCION_CHATS = "gremio_chats"
        private const val SUBCOLECCION_MENSAJES = "mensajes"
    }

    fun observarHazanas(): Flow<Result<List<HazanaGremio>>> = callbackFlow {
        val listener = firestore.collection(COLECCION_HAZANAS)
            .orderBy("creadoEn", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val aplausos = (data["aplausosUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    HazanaGremio(
                        id = doc.id,
                        autorUid = data["autorUid"] as? String ?: "",
                        autorNombre = data["autorNombre"] as? String ?: "",
                        autorUsuario = data["autorUsuario"] as? String ?: "",
                        autorFotoUrl = data["autorFotoUrl"] as? String ?: "",
                        tipo = TipoHazana.desdeClave(data["tipo"] as? String),
                        titulo = data["titulo"] as? String ?: "",
                        detalle = data["detalle"] as? String ?: "",
                        creadoEn = (data["creadoEn"] as? Number)?.toLong() ?: 0L,
                        aplausosUids = aplausos
                    )
                }.orEmpty()
                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    suspend fun publicarHazana(
        autorUid: String,
        autorNombre: String,
        autorUsuario: String,
        autorFotoUrl: String,
        tipo: TipoHazana,
        titulo: String,
        detalle: String
    ): Result<Unit> = runCatching {
        val docRef = firestore.collection(COLECCION_HAZANAS).document()
        val payload = mapOf(
            "autorUid" to autorUid,
            "autorNombre" to autorNombre,
            "autorUsuario" to autorUsuario,
            "autorFotoUrl" to autorFotoUrl,
            "tipo" to tipo.clave,
            "titulo" to titulo.trim(),
            "detalle" to detalle.trim(),
            "creadoEn" to System.currentTimeMillis(),
            "aplausosUids" to emptyList<String>()
        )
        docRef.set(payload).await()
    }

    suspend fun alternarAplauso(
        hazanaId: String,
        uidUsuario: String,
        yaAplaudio: Boolean
    ): Result<Unit> = runCatching {
        val operacion = if (yaAplaudio) {
            FieldValue.arrayRemove(uidUsuario)
        } else {
            FieldValue.arrayUnion(uidUsuario)
        }
        firestore.collection(COLECCION_HAZANAS)
            .document(hazanaId)
            .update("aplausosUids", operacion)
            .await()
    }

    suspend fun eliminarHazana(hazanaId: String): Result<Unit> = runCatching {
        firestore.collection(COLECCION_HAZANAS)
            .document(hazanaId)
            .delete()
            .await()
    }

    fun observarChatsUsuario(uidUsuario: String): Flow<Result<List<ResumenChatGremio>>> = callbackFlow {
        val listener = firestore.collection(COLECCION_CHATS)
            .whereArrayContains("participantes", uidUsuario)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val participantes = (data["participantes"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    ResumenChatGremio(
                        chatId = doc.id,
                        participantes = participantes,
                        ultimoMensaje = data["ultimoMensaje"] as? String ?: "",
                        ultimoAutorUid = data["ultimoAutorUid"] as? String ?: "",
                        ultimaActualizacion = (data["ultimaActualizacion"] as? Number)?.toLong() ?: 0L
                    )
                }.orEmpty().sortedByDescending { it.ultimaActualizacion }
                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    fun observarMensajesChat(uidA: String, uidB: String): Flow<Result<List<MensajeChatGremio>>> = callbackFlow {
        val chatId = UtilidadesChatGremio.generarChatId(uidA, uidB)
        val listener = firestore.collection(COLECCION_CHATS)
            .document(chatId)
            .collection(SUBCOLECCION_MENSAJES)
            .orderBy("enviadoEn", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    MensajeChatGremio(
                        id = doc.id,
                        autorUid = data["autorUid"] as? String ?: "",
                        autorNombre = data["autorNombre"] as? String ?: "",
                        texto = data["texto"] as? String ?: "",
                        enviadoEn = (data["enviadoEn"] as? Number)?.toLong() ?: 0L
                    )
                }.orEmpty()
                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    suspend fun enviarMensajeChat(
        uidEmisor: String,
        nombreEmisor: String,
        uidReceptor: String,
        texto: String
    ): Result<Unit> = runCatching {
        val mensajeLimpio = texto.trim()
        require(mensajeLimpio.isNotBlank()) { "El mensaje no puede estar vacío." }

        val ahora = System.currentTimeMillis()
        val chatId = UtilidadesChatGremio.generarChatId(uidEmisor, uidReceptor)
        val chatRef = firestore.collection(COLECCION_CHATS).document(chatId)

        val resumenChat = mapOf(
            "chatId" to chatId,
            "participantes" to listOf(uidEmisor, uidReceptor).sorted(),
            "ultimoMensaje" to mensajeLimpio,
            "ultimoAutorUid" to uidEmisor,
            "ultimaActualizacion" to ahora
        )
        chatRef.set(resumenChat, SetOptions.merge()).await()

        val mensajeMap = mapOf(
            "autorUid" to uidEmisor,
            "autorNombre" to nombreEmisor,
            "texto" to mensajeLimpio,
            "enviadoEn" to ahora
        )
        chatRef.collection(SUBCOLECCION_MENSAJES).document().set(mensajeMap).await()
    }
}