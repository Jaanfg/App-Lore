package com.jaanfg.lore.viewmodel

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.jaanfg.lore.billing.EventoBillingLore
import com.jaanfg.lore.billing.LoreBillingManager
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.PlanLorePro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SuscripcionViewModel(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    companion object {
        private const val PREFS_PRO = "lore_suscripcion_pro_prefs"
        private const val KEY_PRO_ACTIVO = "pro_activo_"
        private const val KEY_PLAN_ID = "plan_id_"
        private const val KEY_ORIGEN = "origen_"
        private const val KEY_DEBUG_SIM = "debug_sim_"
    }

    private val _uiState = MutableStateFlow(EstadoSuscripcionLore())
    val uiState: StateFlow<EstadoSuscripcionLore> = _uiState.asStateFlow()

    private var appContext: Context? = null
    private var uidActual: String = ""
    private var billingManager: LoreBillingManager? = null

    fun inicializar(context: Context, uid: String) {
        val ctx = context.applicationContext
        appContext = ctx

        if (billingManager == null) {
            billingManager = LoreBillingManager(ctx) { evento ->
                manejarEventoBilling(evento)
            }
            _uiState.update { it.copy(cargandoProductos = true) }
            billingManager?.conectarYConsultar()
        }

        if (uid == uidActual) return
        uidActual = uid

        if (uid.isBlank()) {
            _uiState.update {
                it.copy(
                    esPro = false,
                    planActivoId = "",
                    origen = "FREE",
                    simulacionDebugActiva = false
                )
            }
            return
        }

        cargarCacheLocal(ctx, uid)
        sincronizarDesdeFirestore(ctx, uid)
        billingManager?.consultarSuscripcionesActivas(notificarSiVacio = false)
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
        val esDebug = (context.applicationContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!esDebug || uidActual.isBlank()) return

        val planId = if (activar) PlanLorePro.SEMESTRAL.productId else ""
        val origen = if (activar) "DEBUG_SIMULADO" else "FREE"

        guardarCacheLocal(
            context = context,
            uid = uidActual,
            esPro = activar,
            planId = planId,
            origen = origen,
            debugSim = activar
        )

        _uiState.update {
            it.copy(
                esPro = activar,
                planActivoId = planId,
                origen = origen,
                simulacionDebugActiva = activar,
                actualizadoEnMs = System.currentTimeMillis(),
                mensajeFeedback = if (activar) {
                    "Modo Lore Pro activado en entorno Debug."
                } else {
                    "Simulación Lore Pro desactivada (volviste a plan Gratis)."
                },
                mensajeError = null
            )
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
                val ahora = System.currentTimeMillis()
                val ctx = appContext
                if (ctx != null && uidActual.isNotBlank()) {
                    guardarCacheLocal(
                        context = ctx,
                        uid = uidActual,
                        esPro = true,
                        planId = evento.productId,
                        origen = "GOOGLE_PLAY",
                        debugSim = false
                    )
                    persistirEnFirestore(uidActual, true, evento.productId, "GOOGLE_PLAY", ahora)
                }

                _uiState.update {
                    it.copy(
                        esPro = true,
                        planActivoId = evento.productId,
                        origen = "GOOGLE_PLAY",
                        actualizadoEnMs = ahora,
                        procesandoCompra = false,
                        simulacionDebugActiva = false,
                        mensajeFeedback = if (evento.nuevaCompra) {
                            "¡Bienvenido a Lore Pro! Beneficios activados."
                        } else {
                            "Suscripción Lore Pro restaurada correctamente."
                        },
                        mensajeError = null
                    )
                }
            }

            EventoBillingLore.SinSuscripcionesActivas -> {
                val mantenerDebug = _uiState.value.simulacionDebugActiva
                _uiState.update {
                    it.copy(
                        esPro = mantenerDebug,
                        planActivoId = if (mantenerDebug) it.planActivoId else "",
                        origen = if (mantenerDebug) "DEBUG_SIMULADO" else "FREE",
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

    private fun cargarCacheLocal(context: Context, uid: String) {
        val prefs = context.getSharedPreferences(PREFS_PRO, Context.MODE_PRIVATE)
        val esDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debugSim = esDebug && prefs.getBoolean("$KEY_DEBUG_SIM$uid", false)
        val esProGuardado = prefs.getBoolean("$KEY_PRO_ACTIVO$uid", false) || debugSim
        val planId = prefs.getString("$KEY_PLAN_ID$uid", "").orEmpty()
        val origen = prefs.getString("$KEY_ORIGEN$uid", "FREE").orEmpty()

        _uiState.update {
            it.copy(
                esPro = esProGuardado,
                planActivoId = planId,
                origen = if (esProGuardado) origen.ifBlank { "GOOGLE_PLAY" } else "FREE",
                simulacionDebugActiva = debugSim
            )
        }
    }

    private fun guardarCacheLocal(
        context: Context,
        uid: String,
        esPro: Boolean,
        planId: String,
        origen: String,
        debugSim: Boolean
    ) {
        val prefs = context.getSharedPreferences(PREFS_PRO, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("$KEY_PRO_ACTIVO$uid", esPro)
            .putString("$KEY_PLAN_ID$uid", planId)
            .putString("$KEY_ORIGEN$uid", origen)
            .putBoolean("$KEY_DEBUG_SIM$uid", debugSim)
            .apply()
    }

    private fun sincronizarDesdeFirestore(context: Context, uid: String) {
        viewModelScope.launch {
            runCatching {
                val doc = firestore.collection("usuarios_privados").document(uid).get().await()
                val mapa = doc.get("suscripcionPro") as? Map<*, *> ?: return@runCatching
                val activo = mapa["esPro"] as? Boolean ?: false
                val planId = mapa["planActivoId"] as? String ?: ""
                val origen = mapa["origen"] as? String ?: "GOOGLE_PLAY"

                if (activo && !_uiState.value.simulacionDebugActiva) {
                    guardarCacheLocal(context, uid, true, planId, origen, debugSim = false)
                    _uiState.update {
                        it.copy(
                            esPro = true,
                            planActivoId = planId,
                            origen = origen
                        )
                    }
                }
            }
        }
    }

    private fun persistirEnFirestore(
        uid: String,
        esPro: Boolean,
        planId: String,
        origen: String,
        actualizadoEnMs: Long
    ) {
        viewModelScope.launch {
            val datos = mapOf(
                "suscripcionPro" to mapOf(
                    "esPro" to esPro,
                    "planActivoId" to planId,
                    "origen" to origen,
                    "actualizadoEnMs" to actualizadoEnMs
                )
            )
            runCatching {
                firestore.collection("usuarios_privados")
                    .document(uid)
                    .set(datos, SetOptions.merge())
                    .await()
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeFeedback = null, mensajeError = null) }
    }

    override fun onCleared() {
        billingManager?.desconectar()
        billingManager = null
        super.onCleared()
    }
}