package com.jaanfg.lore.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jaanfg.lore.model.EscalaTextoLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.model.PreferenciasLore
import com.jaanfg.lore.model.TemaVisualLore
import com.jaanfg.lore.repository.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PreferenciasViewModel(
    private val repository: PreferenciasRepository
) : ViewModel() {

    val preferencias: StateFlow<PreferenciasLore> = repository.preferenciasFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PreferenciasLore()
    )

    fun cambiarModoNocturno(activo: Boolean) {
        viewModelScope.launch { repository.actualizarModoNocturno(activo) }
    }

    fun cambiarAltoContraste(activo: Boolean) {
        viewModelScope.launch { repository.actualizarAltoContraste(activo) }
    }

    fun cambiarReducirAnimaciones(activo: Boolean) {
        viewModelScope.launch { repository.actualizarReducirAnimaciones(activo) }
    }

    fun cambiarSonidosActivos(activo: Boolean) {
        viewModelScope.launch { repository.actualizarSonidosActivos(activo) }
    }

    fun cambiarVibracionActiva(activo: Boolean) {
        viewModelScope.launch { repository.actualizarVibracionActiva(activo) }
    }

    fun cambiarEscalaTexto(escala: EscalaTextoLore) {
        viewModelScope.launch { repository.actualizarEscalaTexto(escala) }
    }

    fun cambiarIdioma(idioma: IdiomaLore) {
        viewModelScope.launch { repository.actualizarIdioma(idioma) }
    }

    fun cambiarTemaVisual(tema: TemaVisualLore) {
        viewModelScope.launch { repository.actualizarTemaVisual(tema) }
    }

    fun cambiarMarcoAvatar(marco: MarcoAvatarLore) {
        viewModelScope.launch { repository.actualizarMarcoAvatar(marco) }
    }

    fun restablecerTodo() {
        viewModelScope.launch { repository.restablecerPreferencias() }
    }
}

class PreferenciasViewModelFactory(
    private val repository: PreferenciasRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PreferenciasViewModel::class.java)) {
            return PreferenciasViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}