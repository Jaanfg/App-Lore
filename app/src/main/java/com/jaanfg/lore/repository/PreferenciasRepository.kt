package com.jaanfg.lore.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jaanfg.lore.model.EscalaTextoLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.model.PreferenciasLore
import com.jaanfg.lore.model.TemaVisualLore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.lorePreferenciasDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lore_preferencias_usuario"
)

class PreferenciasRepository(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.lorePreferenciasDataStore

    private object Claves {
        val MODO_NOCTURNO = booleanPreferencesKey("modo_nocturno")
        val ALTO_CONTRASTE = booleanPreferencesKey("alto_contraste")
        val REDUCIR_ANIMACIONES = booleanPreferencesKey("reducir_animaciones")
        val SONIDOS_ACTIVOS = booleanPreferencesKey("sonidos_activos")
        val VIBRACION_ACTIVA = booleanPreferencesKey("vibracion_activa")
        val ESCALA_TEXTO = stringPreferencesKey("escala_texto")
        val IDIOMA = stringPreferencesKey("idioma")
        val TEMA_VISUAL = stringPreferencesKey("tema_visual")
        val MARCO_AVATAR = stringPreferencesKey("marco_avatar")
    }

    val preferenciasFlow: Flow<PreferenciasLore> = dataStore.data
        .catch { excepcion ->
            if (excepcion is IOException) {
                emit(emptyPreferences())
            } else {
                throw excepcion
            }
        }
        .map { prefs ->
            PreferenciasLore(
                modoNocturno = prefs[Claves.MODO_NOCTURNO] ?: false,
                altoContraste = prefs[Claves.ALTO_CONTRASTE] ?: false,
                reducirAnimaciones = prefs[Claves.REDUCIR_ANIMACIONES] ?: false,
                sonidosActivos = prefs[Claves.SONIDOS_ACTIVOS] ?: true,
                vibracionActiva = prefs[Claves.VIBRACION_ACTIVA] ?: true,
                escalaTexto = EscalaTextoLore.desdeClave(prefs[Claves.ESCALA_TEXTO]),
                idioma = IdiomaLore.desdeCodigo(prefs[Claves.IDIOMA]),
                temaVisual = TemaVisualLore.desdeClave(prefs[Claves.TEMA_VISUAL]),
                marcoAvatar = MarcoAvatarLore.desdeClave(prefs[Claves.MARCO_AVATAR])
            )
        }

    suspend fun actualizarModoNocturno(activo: Boolean) {
        dataStore.edit { it[Claves.MODO_NOCTURNO] = activo }
    }

    suspend fun actualizarAltoContraste(activo: Boolean) {
        dataStore.edit { it[Claves.ALTO_CONTRASTE] = activo }
    }

    suspend fun actualizarReducirAnimaciones(activo: Boolean) {
        dataStore.edit { it[Claves.REDUCIR_ANIMACIONES] = activo }
    }

    suspend fun actualizarSonidosActivos(activo: Boolean) {
        dataStore.edit { it[Claves.SONIDOS_ACTIVOS] = activo }
    }

    suspend fun actualizarVibracionActiva(activo: Boolean) {
        dataStore.edit { it[Claves.VIBRACION_ACTIVA] = activo }
    }

    suspend fun actualizarEscalaTexto(escala: EscalaTextoLore) {
        dataStore.edit { it[Claves.ESCALA_TEXTO] = escala.clave }
    }

    suspend fun actualizarIdioma(idioma: IdiomaLore) {
        dataStore.edit { it[Claves.IDIOMA] = idioma.codigo }
    }

    suspend fun actualizarTemaVisual(tema: TemaVisualLore) {
        dataStore.edit { it[Claves.TEMA_VISUAL] = tema.clave }
    }

    suspend fun actualizarMarcoAvatar(marco: MarcoAvatarLore) {
        dataStore.edit { it[Claves.MARCO_AVATAR] = marco.clave }
    }

    suspend fun restablecerPreferencias() {
        dataStore.edit { it.clear() }
    }
}