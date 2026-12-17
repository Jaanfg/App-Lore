package com.javierrfg.lore.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import kotlinx.coroutines.launch

class LoreFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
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
        val tipo = datos["tipo"].orEmpty()
        val emisorUid = datos["emisorUid"].orEmpty()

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

        val canalId = if (tipo == "chat") {
            FcmTokenManager.CANAL_CHAT
        } else {
            FcmTokenManager.CANAL_SOCIAL
        }

        mostrarNotificacion(
            canalId = canalId,
            titulo = titulo,
            cuerpo = cuerpo,
            claveAgrupacion = "${tipo}_${emisorUid}".ifBlank { System.currentTimeMillis().toString() }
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            claveAgrupacion.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(this, canalId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(claveAgrupacion.hashCode(), notificacion)
        }
    }
}