package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.local.IngredienteDao

class IngredientesViewModelFactory(
    private val ingredienteDao: IngredienteDao
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(
                IngredientesViewModel::class.java
            )
        ) {
            @Suppress("UNCHECKED_CAST")
            return IngredientesViewModel(ingredienteDao) as T
        }

        throw IllegalArgumentException(
            "ViewModel desconocido"
        )
    }
}
