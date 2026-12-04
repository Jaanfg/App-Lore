package com.javierrfg.lore.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "misiones")
data class Item(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String = "",
    val titulo: String,
    val asignatura: String,
    val dificultad: String,
    val recompensaXp: Int,
    val descripcion: String,
    val fechaEntrega: String,
    val completada: Boolean = false,
    val jefeDerrotado: Boolean = false,
    val xpOtorgada: Int = 0,
    val fechaCompletada: String = ""
)