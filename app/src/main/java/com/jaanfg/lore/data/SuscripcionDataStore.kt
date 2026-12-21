package com.jaanfg.lore.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

private val Context.suscripcionLoreDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lore_suscripcion_datastore"
)

data class CacheSuscripcionLocal(
    val esPro: Boolean = false,
    val planActivoId: String = "",
    val origen: String = "FREE",
    val expiraEnMs: Long = 0L,
    val actualizadoEnMs: Long = 0L,
    val validadoEnServidor: Boolean = false,
    val simulacionDebugActiva: Boolean = false
)

class SuscripcionDataStore(context: Context) {

    private val dataStore = context.applicationContext.suscripcionLoreDataStore

    companion object {
        private val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")

        fun obtenerClaveMesActual(): String {
            val ym = YearMonth.now(ZONA_CHILE)
            return String.format(Locale.US, "%04d-%02d", ym.year, ym.monthValue)
        }

        fun obtenerClaveDiaActual(): String {
            return LocalDate.now(ZONA_CHILE).toString()
        }
    }

    private fun keyPro(uid: String) = booleanPreferencesKey("pro_activo_$uid")
    private fun keyPlan(uid: String) = stringPreferencesKey("plan_id_$uid")
    private fun keyOrigen(uid: String) = stringPreferencesKey("origen_$uid")
    private fun keyExpira(uid: String) = longPreferencesKey("expira_ms_$uid")
    private fun keyActualizado(uid: String) = longPreferencesKey("actualizado_ms_$uid")
    private fun keyValidadoSrv(uid: String) = booleanPreferencesKey("validado_srv_$uid")
    private fun keyDebugSim(uid: String) = booleanPreferencesKey("debug_sim_$uid")
    private fun keyOcrMes(uid: String) = stringPreferencesKey("ocr_mes_$uid")
    private fun keyOcrUsos(uid: String) = intPreferencesKey("ocr_usos_$uid")

    // Sprint 2: Bono mensual de 2 Escudos Pro, Rescate de Racha y Referidos
    private fun keyEscudosProMes(uid: String) = stringPreferencesKey("escudos_pro_mes_$uid")
    private fun keyRescateRachaDia(uid: String) = stringPreferencesKey("rescate_racha_dia_$uid")
    private fun keyReferidoCanjeado(uid: String) = booleanPreferencesKey("referido_canjeado_$uid")
    private fun keyDiasReferidoGanados(uid: String) = intPreferencesKey("dias_referido_ganados_$uid")

    suspend fun leerCacheSuscripcion(uid: String, permitirDebug: Boolean): CacheSuscripcionLocal {
        if (uid.isBlank()) return CacheSuscripcionLocal()
        val prefs = dataStore.data.first()
        val debugSim = permitirDebug && (prefs[keyDebugSim(uid)] ?: false)
        val expira = prefs[keyExpira(uid)] ?: 0L
        val proGuardado = prefs[keyPro(uid)] ?: false
        val vigente = expira == 0L || expira > System.currentTimeMillis()
        val esProFinal = debugSim || (proGuardado && vigente)

        return CacheSuscripcionLocal(
            esPro = esProFinal,
            planActivoId = if (esProFinal) prefs[keyPlan(uid)].orEmpty() else "",
            origen = when {
                debugSim -> "DEBUG_SIMULADO"
                esProFinal -> prefs[keyOrigen(uid)].orEmpty().ifBlank { "GOOGLE_PLAY" }
                else -> "FREE"
            },
            expiraEnMs = if (esProFinal) expira else 0L,
            actualizadoEnMs = prefs[keyActualizado(uid)] ?: 0L,
            validadoEnServidor = !debugSim && esProFinal && (prefs[keyValidadoSrv(uid)] ?: false),
            simulacionDebugActiva = debugSim
        )
    }

    suspend fun guardarCacheSuscripcion(uid: String, cache: CacheSuscripcionLocal) {
        if (uid.isBlank()) return
        dataStore.edit { prefs ->
            prefs[keyPro(uid)] = cache.esPro
            prefs[keyPlan(uid)] = cache.planActivoId
            prefs[keyOrigen(uid)] = cache.origen
            prefs[keyExpira(uid)] = cache.expiraEnMs
            prefs[keyActualizado(uid)] = cache.actualizadoEnMs
            prefs[keyValidadoSrv(uid)] = cache.validadoEnServidor
            prefs[keyDebugSim(uid)] = cache.simulacionDebugActiva
        }
    }

    suspend fun leerEscaneosOcrMes(uid: String, claveMes: String = obtenerClaveMesActual()): Int {
        if (uid.isBlank()) return 0
        val prefs = dataStore.data.first()
        val mesGuardado = prefs[keyOcrMes(uid)].orEmpty()
        return if (mesGuardado == claveMes) {
            (prefs[keyOcrUsos(uid)] ?: 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    suspend fun incrementarEscaneoOcrMes(uid: String, claveMes: String = obtenerClaveMesActual()): Int {
        if (uid.isBlank()) return 0
        var nuevoTotal = 0
        dataStore.edit { prefs ->
            val mesGuardado = prefs[keyOcrMes(uid)].orEmpty()
            val previos = if (mesGuardado == claveMes) (prefs[keyOcrUsos(uid)] ?: 0).coerceAtLeast(0) else 0
            nuevoTotal = previos + 1
            prefs[keyOcrMes(uid)] = claveMes
            prefs[keyOcrUsos(uid)] = nuevoTotal
        }
        return nuevoTotal
    }

    /**
     * Devuelve true solo la primera vez en el mes actual para entregar los +2 Escudos Pro.
     */
    suspend fun reclamarBonoMensualEscudosProSiCorresponde(
        uid: String,
        claveMes: String = obtenerClaveMesActual()
    ): Boolean {
        if (uid.isBlank()) return false
        var correspondeEntregar = false
        dataStore.edit { prefs ->
            val mesEntregado = prefs[keyEscudosProMes(uid)].orEmpty()
            if (mesEntregado != claveMes) {
                prefs[keyEscudosProMes(uid)] = claveMes
                correspondeEntregar = true
            }
        }
        return correspondeEntregar
    }

    suspend fun yaRescatoRachaHoy(uid: String, claveDia: String = obtenerClaveDiaActual()): Boolean {
        if (uid.isBlank()) return false
        val prefs = dataStore.data.first()
        return prefs[keyRescateRachaDia(uid)].orEmpty() == claveDia
    }

    suspend fun marcarRescateRachaHoy(uid: String, claveDia: String = obtenerClaveDiaActual()) {
        if (uid.isBlank()) return
        dataStore.edit { prefs ->
            prefs[keyRescateRachaDia(uid)] = claveDia
        }
    }

    suspend fun yaCanjeoReferido(uid: String): Boolean {
        if (uid.isBlank()) return false
        val prefs = dataStore.data.first()
        return prefs[keyReferidoCanjeado(uid)] ?: false
    }

    suspend fun marcarReferidoCanjeado(uid: String, diasAcumulados: Int) {
        if (uid.isBlank()) return
        dataStore.edit { prefs ->
            prefs[keyReferidoCanjeado(uid)] = true
            prefs[keyDiasReferidoGanados(uid)] = diasAcumulados.coerceIn(0, 30)
        }
    }

    suspend fun leerDiasReferidoGanados(uid: String): Int {
        if (uid.isBlank()) return 0
        val prefs = dataStore.data.first()
        return (prefs[keyDiasReferidoGanados(uid)] ?: 0).coerceIn(0, 30)
    }

    suspend fun limpiarCacheUsuario(uid: String) {
        if (uid.isBlank()) return
        dataStore.edit { prefs ->
            prefs.remove(keyPro(uid))
            prefs.remove(keyPlan(uid))
            prefs.remove(keyOrigen(uid))
            prefs.remove(keyExpira(uid))
            prefs.remove(keyActualizado(uid))
            prefs.remove(keyValidadoSrv(uid))
            prefs.remove(keyDebugSim(uid))
        }
    }
}