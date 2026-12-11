package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.OnConflictStrategy
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredienteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(ingrediente: IngredienteEntity)

    @Query("SELECT COUNT(*) FROM ingredientes WHERE nombre = :nombre")
    suspend fun contarPorNombre(nombre: String): Int

    @Query("SELECT * FROM ingredientes")
    fun obtenerTodos(): Flow<List<IngredienteEntity>>

    @Query("DELETE FROM ingredientes WHERE id = :id")
    suspend fun eliminar(id: Int)


    @Query("DELETE FROM ingredientes WHERE nombre = :nombre")
    suspend fun eliminarPorNombre(nombre: String)


}
