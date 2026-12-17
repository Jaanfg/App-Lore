package com.javierrfg.lore.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.javierrfg.lore.model.EstadoSolicitudAmistad
import com.javierrfg.lore.model.HazanaGremio
import com.javierrfg.lore.model.MensajeChatGremio
import com.javierrfg.lore.model.ResumenChatGremio
import com.javierrfg.lore.model.SolicitudAmistad
import com.javierrfg.lore.model.TipoHazana
import com.javierrfg.lore.model.UtilidadesChatGremio
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

enum class ResultadoEnvioSolicitud {
    ENVIADA,
    YA_EXISTE_SOLICITUD_RECIBIDA
}

class GremioRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    companion object {
        private const val COLECCION_HAZANAS = "gremio_hazanas"
        private const val COLECCION_CHATS = "gremio_chats"
        private const val SUBCOLECCION_MENSAJES = "mensajes"
        private const val COLECCION_SOLICITUDES = "solicitudes_amistad"
        private const val COLECCION_USUARIOS_PUBLICOS = "usuarios_publicos"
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

    // CHATS Y CONTADOR DE NO LEÍDOS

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
                    val mapaNoLeidos = (data["noLeidosPorUid"] as? Map<*, *>)
                        ?.mapNotNull { (clave, valor) ->
                            val uid = clave as? String ?: return@mapNotNull null
                            val conteo = (valor as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                            uid to conteo
                        }
                        ?.toMap()
                        .orEmpty()

                    ResumenChatGremio(
                        chatId = doc.id,
                        participantes = participantes,
                        ultimoMensaje = data["ultimoMensaje"] as? String ?: "",
                        ultimoAutorUid = data["ultimoAutorUid"] as? String ?: "",
                        ultimaActualizacion = (data["ultimaActualizacion"] as? Number)?.toLong() ?: 0L,
                        noLeidosPorUid = mapaNoLeidos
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
            "ultimaActualizacion" to ahora,
            "noLeidosPorUid" to mapOf(
                uidReceptor to FieldValue.increment(1L),
                uidEmisor to 0L
            )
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

    suspend fun marcarChatComoLeido(
        uidPropio: String,
        amigoUid: String
    ): Result<Unit> = runCatching {
        if (uidPropio.isBlank() || amigoUid.isBlank()) return@runCatching
        val chatId = UtilidadesChatGremio.generarChatId(uidPropio, amigoUid)
        val chatRef = firestore.collection(COLECCION_CHATS).document(chatId)
        val snap = chatRef.get().await()
        if (snap.exists()) {
            chatRef.update("noLeidosPorUid.$uidPropio", 0L).await()
        }
    }

    // SOLICITUDES DE AMISTAD MUTUAS

    fun observarSolicitudesRecibidas(uidUsuario: String): Flow<Result<List<SolicitudAmistad>>> = callbackFlow {
        val listener = firestore.collection(COLECCION_SOLICITUDES)
            .whereEqualTo("paraUid", uidUsuario)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    docASolicitud(doc.id, data)
                }?.filter { it.estado == EstadoSolicitudAmistad.PENDIENTE }
                    ?.sortedByDescending { it.creadaEn }
                    .orEmpty()
                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    fun observarSolicitudesEnviadas(uidUsuario: String): Flow<Result<List<SolicitudAmistad>>> = callbackFlow {
        val listener = firestore.collection(COLECCION_SOLICITUDES)
            .whereEqualTo("deUid", uidUsuario)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    docASolicitud(doc.id, data)
                }?.filter { it.estado == EstadoSolicitudAmistad.PENDIENTE }
                    ?.sortedByDescending { it.creadaEn }
                    .orEmpty()
                trySend(Result.success(lista))
            }

        awaitClose { listener.remove() }
    }

    suspend fun enviarSolicitudAmistad(
        deUid: String,
        deNombre: String,
        deUsuario: String,
        deFotoUrl: String,
        paraUid: String,
        paraNombre: String,
        paraUsuario: String,
        paraFotoUrl: String
    ): Result<ResultadoEnvioSolicitud> = runCatching {
        require(deUid.isNotBlank() && paraUid.isNotBlank() && deUid != paraUid) {
            "No puedes enviarte una solicitud de amistad a ti mismo."
        }

        // Si el otro usuario ya te envió solicitud pendiente, evita duplicados sin aceptarla automáticamente
        val idInversa = UtilidadesChatGremio.generarSolicitudId(paraUid, deUid)
        val inversaSnap = firestore.collection(COLECCION_SOLICITUDES).document(idInversa).get().await()
        if (inversaSnap.exists()) {
            val estadoInversa = EstadoSolicitudAmistad.desdeClave(inversaSnap.getString("estado"))
            if (estadoInversa == EstadoSolicitudAmistad.PENDIENTE) {
                return@runCatching ResultadoEnvioSolicitud.YA_EXISTE_SOLICITUD_RECIBIDA
            }
        }

        val ahora = System.currentTimeMillis()
        val solicitudId = UtilidadesChatGremio.generarSolicitudId(deUid, paraUid)
        val payload = mapOf(
            "deUid" to deUid,
            "deNombre" to deNombre.trim(),
            "deUsuario" to deUsuario.trim(),
            "deFotoUrl" to deFotoUrl.trim(),
            "paraUid" to paraUid,
            "paraNombre" to paraNombre.trim(),
            "paraUsuario" to paraUsuario.trim(),
            "paraFotoUrl" to paraFotoUrl.trim(),
            "estado" to EstadoSolicitudAmistad.PENDIENTE.clave,
            "creadaEn" to ahora,
            "actualizadaEn" to ahora
        )

        firestore.collection(COLECCION_SOLICITUDES)
            .document(solicitudId)
            .set(payload)
            .await()

        ResultadoEnvioSolicitud.ENVIADA
    }

    suspend fun aceptarSolicitudAmistad(solicitud: SolicitudAmistad): Result<Unit> = runCatching {
        require(solicitud.id.isNotBlank() && solicitud.deUid.isNotBlank() && solicitud.paraUid.isNotBlank()) {
            "Solicitud de amistad inválida."
        }

        val ahora = System.currentTimeMillis()
        val batch = firestore.batch()

        val solicitudRef = firestore.collection(COLECCION_SOLICITUDES).document(solicitud.id)
        val refReceptor = firestore.collection(COLECCION_USUARIOS_PUBLICOS).document(solicitud.paraUid)
        val refEmisor = firestore.collection(COLECCION_USUARIOS_PUBLICOS).document(solicitud.deUid)

        batch.update(
            solicitudRef,
            mapOf(
                "estado" to EstadoSolicitudAmistad.ACEPTADA.clave,
                "actualizadaEn" to ahora
            )
        )
        batch.update(refReceptor, "amigosUids", FieldValue.arrayUnion(solicitud.deUid))
        batch.update(refEmisor, "amigosUids", FieldValue.arrayUnion(solicitud.paraUid))

        batch.commit().await()
    }

    suspend fun eliminarSolicitudAmistad(solicitudId: String): Result<Unit> = runCatching {
        if (solicitudId.isBlank()) return@runCatching
        firestore.collection(COLECCION_SOLICITUDES)
            .document(solicitudId)
            .delete()
            .await()
    }

    suspend fun eliminarAmistadMutua(uidPropio: String, amigoUid: String): Result<Unit> = runCatching {
        if (uidPropio.isBlank() || amigoUid.isBlank()) return@runCatching
        val batch = firestore.batch()
        val refPropio = firestore.collection(COLECCION_USUARIOS_PUBLICOS).document(uidPropio)
        val refAmigo = firestore.collection(COLECCION_USUARIOS_PUBLICOS).document(amigoUid)
        batch.update(refPropio, "amigosUids", FieldValue.arrayRemove(amigoUid))
        batch.update(refAmigo, "amigosUids", FieldValue.arrayRemove(uidPropio))
        batch.commit().await()
    }

    private fun docASolicitud(id: String, data: Map<String, Any>): SolicitudAmistad {
        return SolicitudAmistad(
            id = id,
            deUid = data["deUid"] as? String ?: "",
            deNombre = data["deNombre"] as? String ?: "",
            deUsuario = data["deUsuario"] as? String ?: "",
            deFotoUrl = data["deFotoUrl"] as? String ?: "",
            paraUid = data["paraUid"] as? String ?: "",
            paraNombre = data["paraNombre"] as? String ?: "",
            paraUsuario = data["paraUsuario"] as? String ?: "",
            paraFotoUrl = data["paraFotoUrl"] as? String ?: "",
            estado = EstadoSolicitudAmistad.desdeClave(data["estado"] as? String),
            creadaEn = (data["creadaEn"] as? Number)?.toLong() ?: 0L,
            actualizadaEn = (data["actualizadaEn"] as? Number)?.toLong() ?: 0L
        )
    }
}