package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val nombre: String,

    val precio: Int,

    val stock: Int,
    @androidx.room.ColumnInfo(defaultValue = "''") val descripcion: String = "",
    @androidx.room.ColumnInfo(defaultValue = "1") val disponible: Boolean = true
)
