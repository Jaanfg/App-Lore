package com.javierrfg.lore.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

object FcmTokenManager {

    const val CANAL_GENERAL = "lore_avisos_generales"
    const val CANAL_CHAT = "lore_chat_gremio"
    const val CANAL_SOCIAL = "lore_social_gremio"

    private const val TAG = "LoreFCM"
    private const val COLECCION_PRIVADOS = "usuarios_privados"

    @Volatile
    var chatAbiertoConUid: String = ""

    fun asegurarCanalesNotificacion(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val canalGeneral = NotificationChannel(
            CANAL_GENERAL,
            "Avisos de Lore",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Recordatorios académicos y avisos generales de campaña en Lore."
            enableVibration(true)
        }

        val canalChat = NotificationChannel(
            CANAL_CHAT,
            "Mensajes de El Gremio",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos instantáneos cuando un amigo te escribe en el chat."
            enableVibration(true)
        }

        val canalSocial = NotificationChannel(
            CANAL_SOCIAL,
            "Solicitudes de amistad",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos cuando alguien te envía o acepta una solicitud de amistad."
            enableVibration(true)
        }

        manager.createNotificationChannel(canalGeneral)
        manager.createNotificationChannel(canalChat)
        manager.createNotificationChannel(canalSocial)
    }

    suspend fun registrarTokenDispositivo(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            Log.d(TAG, "Token FCM activo: $token")
            guardarTokenEnFirestore(uid, token)
        }.onFailure { error ->
            Log.w(TAG, "No se pudo obtener el token FCM: ${error.localizedMessage}")
        }
    }

    suspend fun guardarTokenEnFirestore(uid: String, token: String) {
        if (uid.isBlank() || token.isBlank()) return
        runCatching {
            FirebaseFirestore.getInstance()
                .collection(COLECCION_PRIVADOS)
                .document(uid)
                .set(
                    mapOf(
                        "fcmTokens" to FieldValue.arrayUnion(token),
                        "fcmTokenActualizadoEn" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
                .await()
        }.onFailure { error ->
            Log.w(TAG, "No se pudo guardar el token FCM en Firestore: ${error.localizedMessage}")
        }
    }

    suspend fun desvincularTokenDispositivo(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                FirebaseFirestore.getInstance()
                    .collection(COLECCION_PRIVADOS)
                    .document(uid)
                    .update("fcmTokens", FieldValue.arrayRemove(token))
                    .await()
            }
        }
    }
}