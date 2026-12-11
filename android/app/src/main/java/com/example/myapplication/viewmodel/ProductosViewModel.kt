
package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.local.ProductoEntity
import com.example.myapplication.data.remote.ProductDto
import kotlinx.coroutines.flow.map

class ProductosViewModel(private val appViewModel: AppViewModel) : ViewModel() {
    val productos = appViewModel.products.map { list -> list.map { p ->
        ProductoEntity(Math.toIntExact(requireNotNull(p.id)), p.nombre, p.precio.toInt(), p.stock, p.descripcion.orEmpty(), p.disponible)
    } }
    fun agregarProducto(nombre: String, precio: Int, stock: Int, descripcion: String = "Bebida ficticia sin alcohol", disponible: Boolean = true) {
        if (nombre.isBlank() || precio <= 0 || stock < 0) return
        appViewModel.action {
            appViewModel.repository.api.createProduct(ProductDto(null, nombre.trim(), descripcion, precio.toDouble(), stock, disponible))
            appViewModel.products.value = appViewModel.repository.refreshProducts()
        }
    }
    fun actualizarProducto(producto: ProductoEntity) {
        if (producto.nombre.isBlank() || producto.precio <= 0 || producto.stock < 0) return
        appViewModel.action {
            val original = appViewModel.products.value.first { it.id == producto.id.toLong() }
            appViewModel.repository.api.updateProduct(producto.id.toLong(), original.copy(nombre = producto.nombre.trim(), precio = producto.precio.toDouble(), stock = producto.stock, descripcion = producto.descripcion, disponible = producto.disponible))
            appViewModel.products.value = appViewModel.repository.refreshProducts()
        }
    }
    fun eliminarProducto(producto: ProductoEntity) = appViewModel.action {
        appViewModel.repository.api.deleteProduct(producto.id.toLong())
        appViewModel.products.value = appViewModel.repository.refreshProducts()
    }
}
class ProductosViewModelFactory(private val appViewModel: AppViewModel) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = ProductosViewModel(appViewModel) as T
}
