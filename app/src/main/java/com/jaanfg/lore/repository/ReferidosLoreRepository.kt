package com.jaanfg.lore.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ResultadoCanjeReferido(
    val ok: Boolean,
    val diasOtorgados: Int = 0,
    val diasTotalesReferido: Int = 0,
    val expiraEnMs: Long = 0L,
    val mensaje: String = ""
)

class ReferidosLoreRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    companion object {
        private const val URL_CANJEAR_REFERIDO =
            "https://lore-push-api.vercel.app/api/canjear-referido"

        // Alfabeto sin caracteres confusos (0/O, 1/I/L)
        private const val ALFABETO_CODIGO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    }

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun generarCodigoDeterministico(uid: String): String {
        if (uid.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest("LORE_REF_$uid".toByteArray(Charsets.UTF_8))
        val sufijo = buildString(6) {
            for (i in 0 until 6) {
                val indice = (digest[i].toInt() and 0xFF) % ALFABETO_CODIGO.length
                append(ALFABETO_CODIGO[indice])
            }
        }
        return "LORE-$sufijo"
    }

    fun normalizarCodigo(entrada: String): String {
        val limpio = entrada.trim().uppercase(Locale.US).replace(" ", "")
        return if (limpio.startsWith("LORE-")) limpio else if (limpio.length == 6) "LORE-$limpio" else limpio
    }

    fun construirTextoCompartir(codigo: String, esIngles: Boolean): String {
        return if (esIngles) {
            "Join me on Lore to turn your semester into an adventure! Use my invite code $codigo after completing your first quest and we both unlock 7 days of Lore Pro for free."
        } else {
            "¡Únete a Lore para convertir tu semestre en una aventura! Ingresa mi código de invitación $codigo tras completar tu primera misión y ambos desbloqueamos 7 días de Lore Pro gratis."
        }
    }

    suspend fun asegurarCodigoPublicado(uid: String, nombreVisible: String): String {
        val codigo = generarCodigoDeterministico(uid)
        if (codigo.isBlank()) return ""
        runCatching {
            firestore.collection("codigos_referido")
                .document(codigo)
                .set(
                    mapOf(
                        "uid" to uid,
                        "codigo" to codigo,
                        "nombreVisible" to nombreVisible.ifBlank { "Aventurero" }.take(40),
                        "actualizadoEnMs" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
                .await()
        }
        return codigo
    }

    suspend fun canjearCodigoEnServidor(
        codigoIngresado: String,
        misionesCompletadas: Int
    ): ResultadoCanjeReferido = withContext(Dispatchers.IO) {
        val codigoLimpio = normalizarCodigo(codigoIngresado)
        if (!codigoLimpio.matches(Regex("^LORE-[A-Z0-9]{6}$"))) {
            return@withContext ResultadoCanjeReferido(
                ok = false,
                mensaje = "Formato inválido. El código debe tener la forma LORE-XXXXXX."
            )
        }

        if (misionesCompletadas <= 0) {
            return@withContext ResultadoCanjeReferido(
                ok = false,
                mensaje = "Completa al menos 1 misión académica antes de canjear un código de invitación."
            )
        }

        val idToken = runCatching {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull().orEmpty()

        if (idToken.isBlank()) {
            return@withContext ResultadoCanjeReferido(
                ok = false,
                mensaje = "No se pudo validar tu sesión. Intenta nuevamente."
            )
        }

        val payload = JsonObject().apply {
            addProperty("codigoReferido", codigoLimpio)
            addProperty("misionesCompletadas", misionesCompletadas)
        }

        val request = Request.Builder()
            .url(URL_CANJEAR_REFERIDO)
            .post(gson.toJson(payload).toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $idToken")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val json = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()
                if (!response.isSuccessful || json == null) {
                    val errorSrv = json?.get("error")?.takeIf { !it.isJsonNull }?.asString
                        ?: "No se pudo canjear el código en el servidor (HTTP ${response.code})."
                    return@use ResultadoCanjeReferido(ok = false, mensaje = errorSrv)
                }

                val ok = json.get("ok")?.asBoolean ?: false
                ResultadoCanjeReferido(
                    ok = ok,
                    diasOtorgados = json.get("diasOtorgados")?.takeIf { !it.isJsonNull }?.asInt ?: 0,
                    diasTotalesReferido = json.get("diasTotalesReferido")?.takeIf { !it.isJsonNull }?.asInt ?: 0,
                    expiraEnMs = json.get("expiraEnMs")?.takeIf { !it.isJsonNull }?.asLong ?: 0L,
                    mensaje = json.get("mensaje")?.takeIf { !it.isJsonNull }?.asString
                        ?: if (ok) "¡Código canjeado! Recibiste 7 días de Lore Pro." else "No se pudo canjear el código."
                )
            }
        }.getOrElse {
            ResultadoCanjeReferido(
                ok = false,
                mensaje = "Sin conexión con el servidor de referidos. Intenta de nuevo en unos minutos."
            )
        }
    }
}