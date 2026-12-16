package com.javierrfg.lore.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    @Query("SELECT * FROM misiones WHERE userId = :userId ORDER BY completada ASC, id DESC")
    fun obtenerTodasPorUsuario(userId: String): Flow<List<Item>>

    @Query("SELECT * FROM misiones WHERE userId = :userId ORDER BY completada ASC, id DESC")
    suspend fun obtenerTodasUnaVez(userId: String): List<Item>

    @Query("SELECT * FROM misiones WHERE id = :itemId LIMIT 1")
    suspend fun obtenerPorId(itemId: Int): Item?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(item: Item): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarVarias(items: List<Item>)

    @Update
    suspend fun actualizar(item: Item)

    @Delete
    suspend fun eliminar(item: Item)

    @Query("DELETE FROM misiones WHERE userId = :userId")
    suspend fun eliminarMisionesDeUsuario(userId: String)

    @Query("SELECT * FROM progreso_usuario WHERE userId = :userId LIMIT 1")
    fun observarProgreso(userId: String): Flow<ProgresoUsuario?>

    @Query("SELECT * FROM progreso_usuario WHERE userId = :userId LIMIT 1")
    suspend fun obtenerProgresoActual(userId: String): ProgresoUsuario?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarProgreso(progreso: ProgresoUsuario)

    @Query("DELETE FROM progreso_usuario WHERE userId = :userId")
    suspend fun eliminarProgresoDeUsuario(userId: String)
}