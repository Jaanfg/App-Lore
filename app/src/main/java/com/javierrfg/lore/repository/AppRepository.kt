package com.javierrfg.lore.repository

import com.javierrfg.lore.data.Item
import com.javierrfg.lore.data.ItemDao
import com.javierrfg.lore.data.ProgresoUsuario
import kotlinx.coroutines.flow.Flow

class AppRepository(private val itemDao: ItemDao) {

    fun obtenerMisionesPorUsuario(userId: String): Flow<List<Item>> {
        return itemDao.obtenerTodasPorUsuario(userId)
    }

    suspend fun obtenerMisionPorId(id: Int): Item? {
        return itemDao.obtenerPorId(id)
    }

    suspend fun insertarMision(item: Item) {
        itemDao.insertar(item)
    }

    suspend fun actualizarMision(item: Item) {
        itemDao.actualizar(item)
    }

    suspend fun eliminarMision(item: Item) {
        itemDao.eliminar(item)
    }

    fun observarProgreso(userId: String): Flow<ProgresoUsuario?> {
        return itemDao.observarProgreso(userId)
    }

    suspend fun obtenerProgresoActual(userId: String): ProgresoUsuario {
        return itemDao.obtenerProgresoActual(userId) ?: ProgresoUsuario(userId = userId)
    }

    suspend fun obtenerProgresoSiExiste(userId: String): ProgresoUsuario? {
        return itemDao.obtenerProgresoActual(userId)
    }

    suspend fun guardarProgreso(progreso: ProgresoUsuario) {
        itemDao.guardarProgreso(progreso)
    }
}