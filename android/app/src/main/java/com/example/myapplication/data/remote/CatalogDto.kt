package com.example.myapplication.data.remote

data class ProductDto(val id: Long?, val nombre: String, val descripcion: String?, val precio: Double, val stock: Int, val disponible: Boolean, val version: Long? = null)
data class IngredientMetric(val ingredienteId: Long, val nombre: String, val selecciones: Long)
data class CombinationMetric(val ingredientes: String, val busquedas: Long)
data class RecipeMetric(val recetaId: Long, val nombre: String, val consultas: Long)
data class TrendMetric(val fecha: String, val busquedas: Long)
data class MetricsDto(val ingredientesMasSeleccionados: List<IngredientMetric>, val combinacionesFrecuentes: List<CombinationMetric>,
    val recetasMasConsultadas: List<RecipeMetric>, val tendencias: List<TrendMetric>)
