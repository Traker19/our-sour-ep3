package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "consultas_recetas",
    foreignKeys = [
        ForeignKey(
            entity = RecetaEntity::class,
            parentColumns = ["id"],
            childColumns = ["recetaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recetaId"])
    ]
)
data class ConsultaRecetaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val recetaId: Int,
    val fechaConsulta: Long = System.currentTimeMillis()
)
