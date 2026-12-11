
package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.IngredienteDao
import com.example.myapplication.data.local.IngredienteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class IngredientesViewModel(
    private val ingredienteDao: IngredienteDao
) : ViewModel() {

    val ingredientesGuardados: Flow<List<IngredienteEntity>> =
        ingredienteDao.obtenerTodos()

    fun guardarIngrediente(nombre: String) {
        viewModelScope.launch {
            val cantidad = ingredienteDao.contarPorNombre(nombre)

            if (cantidad == 0) {
                ingredienteDao.insertar(
                    IngredienteEntity(nombre = nombre)
                )
            }
        }
    }

    fun eliminarIngrediente(id: Int) {
        viewModelScope.launch {
            ingredienteDao.eliminar(id)
        }
    }

    fun eliminarIngredientePorNombre(nombre: String) {
        viewModelScope.launch {
            ingredienteDao.eliminarPorNombre(nombre)
        }
    }
}
