
package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {

    @Query("SELECT * FROM productos ORDER BY nombre ASC")
    fun obtenerProductos(): Flow<List<ProductoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProducto(producto: ProductoEntity)

    @Update
    suspend fun actualizarProducto(producto: ProductoEntity)

    @Delete
    suspend fun eliminarProducto(producto: ProductoEntity)

    @Query("SELECT * FROM productos WHERE id = :id LIMIT 1")
    suspend fun obtenerProductoPorId(id: Int): ProductoEntity?

    @Query(
        "SELECT * FROM productos WHERE LOWER(nombre) = LOWER(:nombre) LIMIT 1"
    )
    suspend fun buscarProductoPorNombre(
        nombre: String
    ): ProductoEntity?

    @Query(
        """
        UPDATE productos
        SET stock = stock - :cantidad
        WHERE id = :productoId
        AND stock >= :cantidad
        AND :cantidad > 0
        """
    )
    suspend fun descontarStock(
        productoId: Int,
        cantidad: Int
    ): Int

    @Transaction
    suspend fun procesarCompra(
        productos: List<Pair<Int, Int>>
    ) {
        require(productos.isNotEmpty()) {
            "El carrito está vacío"
        }

        require(
            productos.all {
                it.first > 0 && it.second > 0
            }
        ) {
            "Hay productos inválidos en el carrito"
        }

        val cantidadesPorId = productos
            .groupBy { it.first }
            .mapValues { entrada ->
                entrada.value.sumOf { it.second }
            }

        for ((productoId, cantidad) in cantidadesPorId) {
            val filasActualizadas = descontarStock(
                productoId = productoId,
                cantidad = cantidad
            )

            if (filasActualizadas != 1) {
                throw IllegalStateException(
                    "Stock insuficiente o producto inexistente: $productoId"
                )
            }
        }
    }
}
