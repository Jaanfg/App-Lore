package com.jaanfg.lore.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.jaanfg.lore.model.MisionGrupalIaGremio
import com.jaanfg.lore.model.RaidCooperativaGremio
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CooperativoGremioRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun observarRaids(uidPropio: String): Flow<List<RaidCooperativaGremio>> = callbackFlow {
        if (uidPropio.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("gremio_raids")
            .whereArrayContains("participantesUids", uidPropio)
            .orderBy("creadoEnMs", Query.Direction.DESCENDING)
            .limit(12)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) {
                    return@addSnapshotListener
                }
                val lista = snap.documents.mapNotNull { doc ->
                    runCatching {
                        val danoRaw = doc.get("danoPorUsuario") as? Map<*, *> ?: emptyMap<Any, Any>()
                        val nombresRaw = doc.get("nombresParticipantes") as? Map<*, *> ?: emptyMap<Any, Any>()
                        RaidCooperativaGremio(
                            id = doc.id,
                            titulo = doc.getString("titulo").orEmpty(),
                            asignatura = doc.getString("asignatura").orEmpty(),
                            creadorUid = doc.getString("creadorUid").orEmpty(),
                            creadorNombre = doc.getString("creadorNombre").orEmpty(),
                            participantesUids = (doc.get("participantesUids") as? List<*>)
                                ?.mapNotNull { it as? String } ?: emptyList(),
                            nombresParticipantes = nombresRaw.entries
                                .mapNotNull { (k, v) -> (k as? String)?.let { key -> key to (v as? String ?: "Aventurero") } }
                                .toMap(),
                            vidaMaxima = (doc.getLong("vidaMaxima") ?: 1200L).toInt().coerceAtLeast(100),
                            vidaActual = (doc.getLong("vidaActual") ?: 1200L).toInt().coerceAtLeast(0),
                            danoPorUsuario = danoRaw.entries
                                .mapNotNull { (k, v) -> (k as? String)?.let { key -> key to ((v as? Number)?.toInt() ?: 0) } }
                                .toMap(),
                            recompensaXp = (doc.getLong("recompensaXp") ?: 180L).toInt(),
                            recompensaMonedas = (doc.getLong("recompensaMonedas") ?: 90L).toInt(),
                            recompensasReclamadasUids = (doc.get("recompensasReclamadasUids") as? List<*>)
                                ?.mapNotNull { it as? String } ?: emptyList(),
                            creadoEnMs = doc.getLong("creadoEnMs") ?: 0L,
                            expiraEnMs = doc.getLong("expiraEnMs") ?: 0L
                        )
                    }.getOrNull()
                }
                trySend(lista)
            }

        awaitClose { listener.remove() }
    }

    fun observarMisionesGrupales(uidPropio: String): Flow<List<MisionGrupalIaGremio>> = callbackFlow {
        if (uidPropio.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("gremio_misiones_grupales")
            .whereArrayContains("miembrosUids", uidPropio)
            .orderBy("creadoEnMs", Query.Direction.DESCENDING)
            .limit(12)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) {
                    return@addSnapshotListener
                }
                val lista = snap.documents.mapNotNull { doc ->
                    runCatching {
                        MisionGrupalIaGremio(
                            id = doc.id,
                            titulo = doc.getString("titulo").orEmpty(),
                            descripcion = doc.getString("descripcion").orEmpty(),
                            asignatura = doc.getString("asignatura").orEmpty(),
                            dificultad = doc.getString("dificultad").orEmpty().ifBlank { "Plata" },
                            creadorUid = doc.getString("creadorUid").orEmpty(),
                            creadorNombre = doc.getString("creadorNombre").orEmpty(),
                            miembrosUids = (doc.get("miembrosUids") as? List<*>)
                                ?.mapNotNull { it as? String } ?: emptyList(),
                            completadaPorUids = (doc.get("completadaPorUids") as? List<*>)
                                ?.mapNotNull { it as? String } ?: emptyList(),
                            recompensaXp = (doc.getLong("recompensaXp") ?: 200L).toInt(),
                            creadoEnMs = doc.getLong("creadoEnMs") ?: 0L,
                            generadaConIa = doc.getBoolean("generadaConIa") ?: true
                        )
                    }.getOrNull()
                }
                trySend(lista)
            }

        awaitClose { listener.remove() }
    }

    suspend fun crearRaidCooperativa(
        titulo: String,
        asignatura: String,
        creadorUid: String,
        creadorNombre: String,
        amigosUids: List<String>,
        vidaMaxima: Int = 1200
    ): Result<Unit> = runCatching {
        val participantes = (listOf(creadorUid) + amigosUids).filter { it.isNotBlank() }.distinct()
        val ahora = System.currentTimeMillis()
        val docRef = firestore.collection("gremio_raids").document()
        docRef.set(
            mapOf(
                "titulo" to titulo.trim(),
                "asignatura" to asignatura.trim().ifBlank { "Estudio en Equipo" },
                "creadorUid" to creadorUid,
                "creadorNombre" to creadorNombre.ifBlank { "Aventurero" },
                "participantesUids" to participantes,
                "nombresParticipantes" to mapOf(creadorUid to creadorNombre.ifBlank { "Aventurero" }),
                "vidaMaxima" to vidaMaxima,
                "vidaActual" to vidaMaxima,
                "danoPorUsuario" to mapOf(creadorUid to 0),
                "recompensaXp" to 180,
                "recompensaMonedas" to 90,
                "recompensasReclamadasUids" to emptyList<String>(),
                "creadoEnMs" to ahora,
                "expiraEnMs" to (ahora + 72L * 60L * 60L * 1000L)
            )
        ).await()
    }

    suspend fun atacarRaid(
        raidId: String,
        uid: String,
        nombreVisible: String,
        dano: Int
    ): Result<Boolean> = runCatching {
        val ref = firestore.collection("gremio_raids").document(raidId)
        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            val vidaActual = (snap.getLong("vidaActual") ?: 0L).toInt()
            if (vidaActual <= 0) return@runTransaction true

            val nuevaVida = (vidaActual - dano).coerceAtLeast(0)
            val danoMap = (snap.get("danoPorUsuario") as? Map<*, *>)
                ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> key to ((v as? Number)?.toInt() ?: 0) } }
                ?.toMap()?.toMutableMap() ?: mutableMapOf()
            danoMap[uid] = (danoMap[uid] ?: 0) + dano

            val nombresMap = (snap.get("nombresParticipantes") as? Map<*, *>)
                ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> key to (v as? String ?: "Aventurero") } }
                ?.toMap()?.toMutableMap() ?: mutableMapOf()
            nombresMap[uid] = nombreVisible.ifBlank { "Aventurero" }

            tx.update(
                ref,
                mapOf(
                    "vidaActual" to nuevaVida,
                    "danoPorUsuario" to danoMap,
                    "nombresParticipantes" to nombresMap
                )
            )
            nuevaVida == 0
        }.await()
    }

    suspend fun marcarBotinRaidReclamado(raidId: String, uid: String): Result<Unit> = runCatching {
        firestore.collection("gremio_raids")
            .document(raidId)
            .update("recompensasReclamadasUids", FieldValue.arrayUnion(uid))
            .await()
    }

    suspend fun crearMisionGrupal(
        titulo: String,
        descripcion: String,
        asignatura: String,
        creadorUid: String,
        creadorNombre: String,
        amigosUids: List<String>
    ): Result<Unit> = runCatching {
        val miembros = (listOf(creadorUid) + amigosUids).filter { it.isNotBlank() }.distinct()
        firestore.collection("gremio_misiones_grupales")
            .document()
            .set(
                mapOf(
                    "titulo" to titulo.trim(),
                    "descripcion" to descripcion.trim(),
                    "asignatura" to asignatura.trim().ifBlank { "Estudio Grupal" },
                    "dificultad" to "Plata",
                    "creadorUid" to creadorUid,
                    "creadorNombre" to creadorNombre.ifBlank { "Aventurero" },
                    "miembrosUids" to miembros,
                    "completadaPorUids" to emptyList<String>(),
                    "recompensaXp" to 200,
                    "creadoEnMs" to System.currentTimeMillis(),
                    "generadaConIa" to true
                )
            )
            .await()
    }

    suspend fun marcarMisionGrupalCompletada(misionId: String, uid: String): Result<Unit> = runCatching {
        firestore.collection("gremio_misiones_grupales")
            .document(misionId)
            .update("completadaPorUids", FieldValue.arrayUnion(uid))
            .await()
    }
}