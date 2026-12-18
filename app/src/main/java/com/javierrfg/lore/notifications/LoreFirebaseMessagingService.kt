package com.javierrfg.lore.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.javierrfg.lore.MainActivity
import com.javierrfg.lore.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LoreFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("LoreFCM", "Nuevo token FCM generado: $token")
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (uid.isNotBlank()) {
            serviceScope.launch {
                FcmTokenManager.guardarTokenEnFirestore(uid, token)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val datos = message.data
        val tipo = datos["tipo"].orEmpty().trim()
        val emisorUid = datos["emisorUid"].orEmpty().trim()

        // Si ya estás dentro de esa conversación en pantalla, no interrumpimos con un banner
        if (tipo == "chat" && emisorUid.isNotBlank() && FcmTokenManager.chatAbiertoConUid == emisorUid) {
            return
        }

        val titulo = datos["titulo"]
            ?.takeIf { it.isNotBlank() }
            ?: message.notification?.title
            ?: "Lore"

        val cuerpo = datos["cuerpo"]
            ?.takeIf { it.isNotBlank() }
            ?: message.notification?.body
            ?: return

        val canalId = when {
            tipo == "chat" -> FcmTokenManager.CANAL_CHAT
            tipo.isNotBlank() -> FcmTokenManager.CANAL_SOCIAL
            else -> FcmTokenManager.CANAL_GENERAL
        }

        val claveAgrupacion = if (tipo.isNotBlank() || emisorUid.isNotBlank()) {
            "${tipo}_${emisorUid}"
        } else {
            System.currentTimeMillis().toString()
        }

        mostrarNotificacion(
            canalId = canalId,
            titulo = titulo,
            cuerpo = cuerpo,
            claveAgrupacion = claveAgrupacion
        )
    }

    private fun mostrarNotificacion(
        canalId: String,
        titulo: String,
        cuerpo: String,
        claveAgrupacion: String
    ) {
        FcmTokenManager.asegurarCanalesNotificacion(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val tienePermiso = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!tienePermiso) return
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val requestCode = claveAgrupacion.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(this, canalId)
            .setSmallIcon(R.drawable.ic_notificacion_lore)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(requestCode, notificacion)
        }
    }
}