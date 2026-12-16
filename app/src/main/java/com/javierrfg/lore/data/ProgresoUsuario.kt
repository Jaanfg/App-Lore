package com.javierrfg.lore.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "progreso_usuario")
data class ProgresoUsuario(
    @PrimaryKey
    val userId: String,
    val monedas: Int = 0,
    val llaves: Int = 0,
    val xpExtra: Int = 0,
    val cofresAbiertos: Int = 0,
    val escudosRacha: Int = 0,
    val tituloHeroe: String = "Aprendiz del Código",
    val tutorialVisto: Boolean = false,
    val tutorialCompletado: Boolean = false
)