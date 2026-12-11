package com.example.myapplication.data.remote

data class RecipeDto(val id: Long?, val nombre: String, val descripcion: String?, val instrucciones: String,
    val tiempoPreparacion: Int, val disponible: Boolean)
data class AddDoseRequest(val ingredienteId: Long, val cantidad: Double, val unidadMedida: String)
data class RecipeIngredientDto(val id: Long, val ingrediente: IngredienteDto, val cantidad: Double, val unidadMedida: String) {
    fun dose() = DoseDto(ingrediente.id, ingrediente.nombre, cantidad, unidadMedida, ingrediente.productoId)
}
