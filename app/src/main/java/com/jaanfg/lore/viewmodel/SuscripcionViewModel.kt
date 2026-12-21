package com.jaanfg.lore.viewmodel

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jaanfg.lore.billing.EventoBillingLore
import com.jaanfg.lore.billing.LoreBillingManager
import com.jaanfg.lore.data.CacheSuscripcionLocal
import com.jaanfg.lore.data.SuscripcionDataStore
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.PlanLorePro
import com.jaanfg.lore.repository.ReferidosLoreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

private data class RespuestaValidacionServidor(
    val ok: Boolean,
    val esPro: Boolean,
    val planActivoId: String,
    val origen: String,
    val expiraEnMs: Long,
    val error: String? = null
)

class SuscripcionViewModel(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val referidosRepository: ReferidosLoreRepository = ReferidosLoreRepository()
) : ViewModel() {

    companion object {
        private const val URL_VALIDAR_SUSCRIPCION =
            "https://lore-push-api.vercel.app/api/validar-suscripcion"
    }

    private val _uiState = MutableStateFlow(EstadoSuscripcionLore())
    val uiState: StateFlow<EstadoSuscripcionLore> = _uiState.asStateFlow()

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private var appContext: Context? = null
    private var dataStore: SuscripcionDataStore? = null
    private var uidActual: String = ""
    private var billingManager: LoreBillingManager? = null
    private var firestoreListener: ListenerRegistration? = null

    fun inicializar(context: Context, uid: String, nombreVisible: String = "") {
        val ctx = context.applicationContext
        appContext = ctx
        if (dataStore == null) {
            dataStore = SuscripcionDataStore(ctx)
        }

        if (billingManager == null) {
            billingManager = LoreBillingManager(ctx) { evento ->
                manejarEventoBilling(evento)
            }
            _uiState.update { it.copy(cargandoProductos = true) }
            billingManager?.conectarYConsultar()
        }

        if (uid == uidActual) return
        uidActual = uid
        firestoreListener?.remove()
        firestoreListener = null

        if (uid.isBlank()) {
            _uiState.update {
                it.copy(
                    esPro = false,
                    planActivoId = "",
                    origen = "FREE",
                    expiraEnMs = 0L,
                    validadoEnServidor = false,
                    simulacionDebugActiva = false,
                    escaneosOcrUsadosMes = 0,
                    codigoReferidoPropio = "",
                    referidoCanjeado = false,
                    diasReferidoGanados = 0,
                    contextoPaywallActivo = null
                )
            }
            return
        }

        val codigoPropio = referidosRepository.generarCodigoDeterministico(uid)
        _uiState.update { it.copy(codigoReferidoPropio = codigoPropio) }

        viewModelScope.launch {
            referidosRepository.asegurarCodigoPublicado(uid, nombreVisible)
        }

        cargarCacheYCuotaLocal(ctx, uid)
        observarEntitlementEnFirestore(ctx, uid)
        billingManager?.consultarSuscripcionesActivas(notificarSiVacio = false)
    }

    fun abrirPaywall(contexto: ContextoPaywallPro) {
        _uiState.update {
            it.copy(
                contextoPaywallActivo = contexto,
                mensajeError = null
            )
        }
    }

    fun cerrarPaywall() {
        _uiState.update { it.copy(contextoPaywallActivo = null) }
    }

    fun construirTextoInvitacion(esIngles: Boolean): String {
        val codigo = _uiState.value.codigoReferidoPropio
        if (codigo.isBlank()) return ""
        return referidosRepository.construirTextoCompartir(codigo, esIngles)
    }

    fun canjearCodigoReferido(
        context: Context,
        codigoIngresado: String,
        misionesCompletadas: Int
    ) {
        val uid = uidActual
        if (uid.isBlank() || _uiState.value.procesandoReferido) return

        val codigoNormalizado = referidosRepository.normalizarCodigo(codigoIngresado)
        if (codigoNormalizado == _uiState.value.codigoReferidoPropio) {
            _uiState.update {
                it.copy(mensajeError = "No puedes canjear tu propio código de invitación.")
            }
            return
        }

        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    procesandoReferido = true,
                    mensajeError = null,
                    mensajeFeedback = null
                )
            }

            val res = referidosRepository.canjearCodigoEnServidor(
                codigoIngresado = codigoNormalizado,
                misionesCompletadas = misionesCompletadas
            )

            if (res.ok) {
                val ahora = System.currentTimeMillis()
                store.marcarReferidoCanjeado(uid, res.diasTotalesReferido)

                val mantienePlay = _uiState.value.origen == "GOOGLE_PLAY" && _uiState.value.esPro
                val origenFinal = if (mantienePlay) "GOOGLE_PLAY" else "REFERIDO"
                val planFinal = if (mantienePlay) _uiState.value.planActivoId else "lore_pro_referido"

                store.guardarCacheSuscripcion(
                    uid = uid,
                    cache = CacheSuscripcionLocal(
                        esPro = true,
                        planActivoId = planFinal,
                        origen = origenFinal,
                        expiraEnMs = res.expiraEnMs,
                        actualizadoEnMs = ahora,
                        validadoEnServidor = true,
                        simulacionDebugActiva = false
                    )
                )

                _uiState.update {
                    it.copy(
                        esPro = true,
                        planActivoId = planFinal,
                        origen = origenFinal,
                        expiraEnMs = res.expiraEnMs,
                        actualizadoEnMs = ahora,
                        validadoEnServidor = true,
                        simulacionDebugActiva = false,
                        referidoCanjeado = true,
                        diasReferidoGanados = res.diasTotalesReferido,
                        procesandoReferido = false,
                        mensajeFeedback = res.mensaje,
                        mensajeError = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        procesandoReferido = false,
                        mensajeError = res.mensaje
                    )
                }
            }
        }
    }

    fun verificarBonoMensualEscudosPro(
        context: Context,
        onEntregarEscudos: (Int) -> Unit
    ) {
        val uid = uidActual
        if (uid.isBlank() || !_uiState.value.esPro) return
        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }
        viewModelScope.launch {
            if (store.reclamarBonoMensualEscudosProSiCorresponde(uid)) {
                onEntregarEscudos(2)
            }
        }
    }

    suspend fun yaRescatoRachaHoy(context: Context): Boolean {
        val uid = uidActual
        if (uid.isBlank()) return false
        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }
        return store.yaRescatoRachaHoy(uid)
    }

    fun marcarRescateRachaHoy(context: Context) {
        val uid = uidActual
        if (uid.isBlank()) return
        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }
        viewModelScope.launch {
            store.marcarRescateRachaHoy(uid)
        }
    }

    fun registrarEscaneoOcr(context: Context) {
        val uid = uidActual
        if (uid.isBlank() || _uiState.value.esPro) return
        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }
        viewModelScope.launch {
            val nuevoTotal = store.incrementarEscaneoOcrMes(uid)
            _uiState.update { it.copy(escaneosOcrUsadosMes = nuevoTotal) }
        }
    }

    fun refrescarCuotaOcr(context: Context) {
        val uid = uidActual
        if (uid.isBlank()) return
        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }
        viewModelScope.launch {
            val usados = store.leerEscaneosOcrMes(uid)
            _uiState.update { it.copy(escaneosOcrUsadosMes = usados) }
        }
    }

    fun iniciarCompra(activity: Activity, plan: PlanLorePro) {
        if (_uiState.value.procesandoCompra) return
        _uiState.update { it.copy(procesandoCompra = true, mensajeError = null, mensajeFeedback = null) }
        val iniciado = billingManager?.iniciarFlujoSuscripcion(activity, plan) ?: false
        if (!iniciado) {
            _uiState.update { it.copy(procesandoCompra = false) }
        }
    }

    fun restaurarCompras() {
        _uiState.update { it.copy(procesandoCompra = true, mensajeError = null, mensajeFeedback = null) }
        billingManager?.consultarSuscripcionesActivas(notificarSiVacio = true)
    }

    fun alternarSimulacionProDebug(context: Context, activar: Boolean) {
        val esDebug = esCompilacionDebug(context)
        val uid = uidActual
        if (!esDebug || uid.isBlank()) return

        val store = dataStore ?: SuscripcionDataStore(context.applicationContext).also { dataStore = it }
        val planId = if (activar) PlanLorePro.SEMESTRAL.productId else ""
        val origen = if (activar) "DEBUG_SIMULADO" else "FREE"
        val ahora = System.currentTimeMillis()

        viewModelScope.launch {
            store.guardarCacheSuscripcion(
                uid = uid,
                cache = CacheSuscripcionLocal(
                    esPro = activar,
                    planActivoId = planId,
                    origen = origen,
                    expiraEnMs = 0L,
                    actualizadoEnMs = ahora,
                    validadoEnServidor = false,
                    simulacionDebugActiva = activar
                )
            )
            _uiState.update {
                it.copy(
                    esPro = activar,
                    planActivoId = planId,
                    origen = origen,
                    expiraEnMs = 0L,
                    actualizadoEnMs = ahora,
                    validadoEnServidor = false,
                    simulacionDebugActiva = activar,
                    contextoPaywallActivo = if (activar) null else it.contextoPaywallActivo,
                    mensajeFeedback = if (activar) {
                        "Modo Lore Pro activado en entorno Debug."
                    } else {
                        "Simulación Lore Pro desactivada."
                    },
                    mensajeError = null
                )
            }
        }
    }

    private fun manejarEventoBilling(evento: EventoBillingLore) {
        when (evento) {
            is EventoBillingLore.ConexionLista -> {
                _uiState.update {
                    it.copy(
                        conectadoPlayBilling = evento.conectado,
                        cargandoProductos = if (evento.conectado) it.cargandoProductos else false
                    )
                }
            }

            is EventoBillingLore.ProductosCargados -> {
                _uiState.update {
                    it.copy(
                        cargandoProductos = false,
                        preciosRealesPlay = evento.preciosPorProductId
                    )
                }
            }

            is EventoBillingLore.SuscripcionActivaDetectada -> {
                procesarCompraVerificadaConServidor(
                    productId = evento.productId,
                    purchaseToken = evento.purchaseToken,
                    esNuevaCompra = evento.nuevaCompra
                )
            }

            EventoBillingLore.SinSuscripcionesActivas -> {
                val mantenerDebug = _uiState.value.simulacionDebugActiva
                val mantenerServidor = _uiState.value.validadoEnServidor &&
                        _uiState.value.esPro &&
                        (_uiState.value.expiraEnMs == 0L || _uiState.value.expiraEnMs > System.currentTimeMillis())

                _uiState.update {
                    it.copy(
                        esPro = mantenerDebug || mantenerServidor,
                        planActivoId = if (mantenerDebug || mantenerServidor) it.planActivoId else "",
                        origen = when {
                            mantenerDebug -> "DEBUG_SIMULADO"
                            mantenerServidor -> it.origen
                            else -> "FREE"
                        },
                        procesandoCompra = false,
                        mensajeFeedback = "No se encontraron suscripciones activas en tu cuenta de Google Play."
                    )
                }
            }

            EventoBillingLore.CompraCancelada -> {
                _uiState.update {
                    it.copy(
                        procesandoCompra = false,
                        mensajeFeedback = "Compra cancelada."
                    )
                }
            }

            EventoBillingLore.CompraPendiente -> {
                _uiState.update {
                    it.copy(
                        procesandoCompra = false,
                        mensajeFeedback = "Pago pendiente en Google Play. Tu plan Lore Pro se activará apenas se confirme."
                    )
                }
            }

            is EventoBillingLore.Error -> {
                _uiState.update {
                    it.copy(
                        procesandoCompra = false,
                        cargandoProductos = false,
                        mensajeError = evento.mensaje
                    )
                }
            }
        }
    }

    private fun procesarCompraVerificadaConServidor(
        productId: String,
        purchaseToken: String,
        esNuevaCompra: Boolean
    ) {
        val uid = uidActual
        val ctx = appContext
        val store = dataStore
        val ahora = System.currentTimeMillis()

        viewModelScope.launch {
            val respuestaServidor = if (uid.isNotBlank() && purchaseToken.isNotBlank()) {
                validarCompraEnBackend(
                    packageName = ctx?.packageName ?: "com.jaanfg.lore",
                    productId = productId,
                    purchaseToken = purchaseToken
                )
            } else {
                null
            }

            val validadoPorServidor = respuestaServidor?.ok == true && respuestaServidor.esPro
            val expiraFinal = respuestaServidor?.expiraEnMs ?: 0L
            val planFinal = respuestaServidor?.planActivoId?.ifBlank { productId } ?: productId
            val origenFinal = respuestaServidor?.origen?.ifBlank { "GOOGLE_PLAY" } ?: "GOOGLE_PLAY"

            if (uid.isNotBlank() && store != null) {
                store.guardarCacheSuscripcion(
                    uid = uid,
                    cache = CacheSuscripcionLocal(
                        esPro = true,
                        planActivoId = planFinal,
                        origen = origenFinal,
                        expiraEnMs = expiraFinal,
                        actualizadoEnMs = ahora,
                        validadoEnServidor = validadoPorServidor,
                        simulacionDebugActiva = false
                    )
                )
            }

            val mensaje = when {
                esNuevaCompra && validadoPorServidor -> "¡Bienvenido a Lore Pro! Suscripción verificada en el servidor."
                esNuevaCompra -> "¡Bienvenido a Lore Pro! Activado localmente (se sincronizará al conectar con el servidor)."
                else -> "Suscripción Lore Pro restaurada correctamente."
            }

            _uiState.update {
                it.copy(
                    esPro = true,
                    planActivoId = planFinal,
                    origen = origenFinal,
                    expiraEnMs = expiraFinal,
                    actualizadoEnMs = ahora,
                    validadoEnServidor = validadoPorServidor,
                    procesandoCompra = false,
                    simulacionDebugActiva = false,
                    contextoPaywallActivo = null,
                    mensajeFeedback = mensaje,
                    mensajeError = null
                )
            }
        }
    }

    private suspend fun validarCompraEnBackend(
        packageName: String,
        productId: String,
        purchaseToken: String
    ): RespuestaValidacionServidor? = withContext(Dispatchers.IO) {
        val idToken = runCatching {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull().orEmpty()

        if (idToken.isBlank()) return@withContext null

        val payload = JsonObject().apply {
            addProperty("packageName", packageName)
            addProperty("productId", productId)
            addProperty("purchaseToken", purchaseToken)
        }

        val request = Request.Builder()
            .url(URL_VALIDAR_SUSCRIPCION)
            .post(gson.toJson(payload).toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $idToken")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful || body.isBlank()) return@use null
                val json = JsonParser.parseString(body).asJsonObject
                RespuestaValidacionServidor(
                    ok = json.get("ok")?.asBoolean ?: false,
                    esPro = json.get("esPro")?.asBoolean ?: false,
                    planActivoId = json.get("planActivoId")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    origen = json.get("origen")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    expiraEnMs = json.get("expiraEnMs")?.takeIf { !it.isJsonNull }?.asLong ?: 0L,
                    error = json.get("error")?.takeIf { !it.isJsonNull }?.asString
                )
            }
        }.getOrNull()
    }

    private fun cargarCacheYCuotaLocal(context: Context, uid: String) {
        val store = dataStore ?: SuscripcionDataStore(context).also { dataStore = it }
        val permitirDebug = esCompilacionDebug(context)
        viewModelScope.launch {
            val cache = store.leerCacheSuscripcion(uid, permitirDebug)
            val ocrUsados = store.leerEscaneosOcrMes(uid)
            val referidoCanjeado = store.yaCanjeoReferido(uid)
            val diasReferido = store.leerDiasReferidoGanados(uid)
            _uiState.update {
                it.copy(
                    esPro = cache.esPro,
                    planActivoId = cache.planActivoId,
                    origen = cache.origen,
                    expiraEnMs = cache.expiraEnMs,
                    actualizadoEnMs = cache.actualizadoEnMs,
                    validadoEnServidor = cache.validadoEnServidor,
                    simulacionDebugActiva = cache.simulacionDebugActiva,
                    escaneosOcrUsadosMes = ocrUsados,
                    referidoCanjeado = referidoCanjeado,
                    diasReferidoGanados = diasReferido
                )
            }
        }
    }

    private fun observarEntitlementEnFirestore(context: Context, uid: String) {
        val store = dataStore ?: SuscripcionDataStore(context).also { dataStore = it }
        firestoreListener?.remove()
        firestoreListener = firestore.collection("usuarios_privados")
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                val mapa = snapshot.get("suscripcionPro") as? Map<*, *> ?: return@addSnapshotListener
                val activoServidor = mapa["esPro"] as? Boolean ?: false
                val planId = mapa["planActivoId"] as? String ?: ""
                val origen = mapa["origen"] as? String ?: "GOOGLE_PLAY"
                val expiraEnMs = (mapa["expiraEnMs"] as? Number)?.toLong() ?: 0L
                val actualizadoEnMs = (mapa["actualizadoEnMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                val diasReferidoSrv = (mapa["diasReferidoAcumulados"] as? Number)?.toInt() ?: _uiState.value.diasReferidoGanados
                val vigente = expiraEnMs == 0L || expiraEnMs > System.currentTimeMillis()
                val esProReal = activoServidor && vigente

                if (_uiState.value.simulacionDebugActiva) return@addSnapshotListener

                viewModelScope.launch {
                    store.guardarCacheSuscripcion(
                        uid = uid,
                        cache = CacheSuscripcionLocal(
                            esPro = esProReal,
                            planActivoId = if (esProReal) planId else "",
                            origen = if (esProReal) origen else "FREE",
                            expiraEnMs = if (esProReal) expiraEnMs else 0L,
                            actualizadoEnMs = actualizadoEnMs,
                            validadoEnServidor = esProReal,
                            simulacionDebugActiva = false
                        )
                    )
                    _uiState.update {
                        it.copy(
                            esPro = esProReal,
                            planActivoId = if (esProReal) planId else "",
                            origen = if (esProReal) origen else "FREE",
                            expiraEnMs = if (esProReal) expiraEnMs else 0L,
                            actualizadoEnMs = actualizadoEnMs,
                            validadoEnServidor = esProReal,
                            diasReferidoGanados = diasReferidoSrv.coerceIn(0, 30)
                        )
                    }
                }
            }
    }

    private fun esCompilacionDebug(context: Context): Boolean {
        return (context.applicationContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }

    override fun onCleared() {
        firestoreListener?.remove()
        firestoreListener = null
        billingManager?.desconectar()
        billingManager = null
        super.onCleared()
    }
}