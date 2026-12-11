package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.local.RecetaEntity
import com.example.myapplication.data.remote.*
import kotlinx.coroutines.flow.map

class RecetasViewModel(private val appViewModel: AppViewModel) : ViewModel() {
    val recetas = appViewModel.recipes.map { list -> list.map { r ->
        RecetaEntity(Math.toIntExact(requireNotNull(r.id)), r.nombre, r.descripcion.orEmpty(), r.instrucciones)
    } }
    fun guardarReceta(receta: RecetaEntity) = appViewModel.action {
        require(receta.nombre.isNotBlank() && receta.preparacion.isNotBlank()) { "Completa nombre e instrucciones" }
        val original = appViewModel.recipes.value.firstOrNull { it.id == receta.id.toLong() }
        val dto = original?.copy(nombre = receta.nombre.trim(), descripcion = receta.ingredientes, instrucciones = receta.preparacion)
            ?: RecipeDto(null, receta.nombre.trim(), receta.ingredientes, receta.preparacion, 5, true)
        if (original == null) appViewModel.repository.api.createRecipe(dto)
        else appViewModel.repository.api.updateRecipe(receta.id.toLong(), dto)
        appViewModel.recipes.value = appViewModel.repository.refreshRecipes()
    }
    fun eliminarReceta(receta: RecetaEntity) = appViewModel.action {
        appViewModel.repository.api.deleteRecipe(receta.id.toLong())
        appViewModel.recipes.value = appViewModel.repository.refreshRecipes()
    }
}
class RecetasViewModelFactory(private val appViewModel: AppViewModel) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = RecetasViewModel(appViewModel) as T
}
