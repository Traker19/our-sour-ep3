package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecetaDao {

    @Query("SELECT * FROM recetas ORDER BY nombre ASC")
    fun obtenerRecetas(): Flow<List<RecetaEntity>>

    @Query("SELECT * FROM recetas WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Int): RecetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(receta: RecetaEntity): Long

    @Update
    suspend fun actualizar(receta: RecetaEntity)

    @Delete
    suspend fun eliminar(receta: RecetaEntity)

    @Query("SELECT COUNT(*) FROM recetas")
    suspend fun contarRecetas(): Int
}
