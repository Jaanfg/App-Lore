package com.javierrfg.lore.notifications

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object PushNotificationSender {

    private const val VERCEL_NOTIFY_URL = "https://lore-push-api.vercel.app/api/notify"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun enviarNotificacionChat(
        paraUid: String,
        nombreEmisor: String,
        textoMensaje: String
    ) {
        val titulo = nombreEmisor.trim().ifBlank { "Nuevo mensaje en El Gremio" }
        val cuerpo = textoMensaje.trim().take(180)
        if (cuerpo.isBlank()) return
        enviar(
            tipo = "chat",
            paraUid = paraUid,
            titulo = titulo,
            cuerpo = cuerpo
        )
    }

    suspend fun enviarNotificacionSolicitudAmistad(
        paraUid: String,
        nombreEmisor: String
    ) {
        val remitente = nombreEmisor.trim().ifBlank { "Un aventurero" }
        enviar(
            tipo = "solicitud_amistad",
            paraUid = paraUid,
            titulo = "Nueva solicitud de amistad",
            cuerpo = "$remitente te envió una solicitud de amistad en Lore."
        )
    }

    suspend fun enviarNotificacionSolicitudAceptada(
        paraUid: String,
        nombreAceptador: String
    ) {
        val amigo = nombreAceptador.trim().ifBlank { "Tu nuevo amigo" }
        enviar(
            tipo = "solicitud_aceptada",
            paraUid = paraUid,
            titulo = "¡Solicitud de amistad aceptada!",
            cuerpo = "$amigo aceptó tu solicitud. Ya pueden chatear en El Gremio."
        )
    }

    private suspend fun enviar(
        tipo: String,
        paraUid: String,
        titulo: String,
        cuerpo: String
    ) = withContext(Dispatchers.IO) {
        if (paraUid.isBlank()) {
            return@withContext
        }

        runCatching {
            val idToken = FirebaseAuth.getInstance()
                .currentUser
                ?.getIdToken(false)
                ?.await()
                ?.token
                .orEmpty()

            if (idToken.isBlank()) return@runCatching

            val payload = JSONObject().apply {
                put("tipo", tipo)
                put("paraUid", paraUid)
                put("titulo", titulo)
                put("cuerpo", cuerpo)
            }

            val request = Request.Builder()
                .url(VERCEL_NOTIFY_URL)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { /* respuesta procesada en segundo plano */ }
        }
    }
}