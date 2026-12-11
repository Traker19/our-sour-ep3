package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class EstadisticaReceta(
    val recetaId: Int,
    val nombre: String,
    val totalConsultas: Int
)

@Dao
interface ConsultaRecetaDao {

    // Registrar cada vez que un cliente consulta una receta
    @Insert
    suspend fun registrarConsulta(
        consulta: ConsultaRecetaEntity
    )

    // Obtener la cantidad total de consultas
    @Query(
        """
        SELECT COUNT(*)
        FROM consultas_recetas
        """
    )
    fun obtenerTotalConsultas(): Flow<Int>

    // Obtener las recetas más consultadas
    @Query(
        """
        SELECT
            r.id AS recetaId,
            r.nombre AS nombre,
            COUNT(c.id) AS totalConsultas
        FROM recetas r
        LEFT JOIN consultas_recetas c
            ON r.id = c.recetaId
        GROUP BY r.id, r.nombre
        ORDER BY totalConsultas DESC, r.nombre ASC
        """
    )
    fun obtenerEstadisticasRecetas():
            Flow<List<EstadisticaReceta>>
}
