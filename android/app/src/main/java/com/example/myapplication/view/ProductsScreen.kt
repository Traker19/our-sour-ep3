package com.example.myapplication.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.viewmodel.ProductosViewModel

@Composable
fun ProductsScreen(
    productosViewModel: ProductosViewModel,
    onAgregarCarrito: (Int, Int) -> Unit,
    onVerCarritoClick: () -> Unit,
    onVolverClick: () -> Unit
) {
    val productos by productosViewModel.productos
        .collectAsState(initial = emptyList())

    var mensaje by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            text = "Catálogo de productos",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(12.dp))

        if (mensaje.isNotEmpty()) {
            Text(
                text = mensaje,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
        }

        if (productos.isEmpty()) {
            Text(
                text = "No hay productos registrados. " +
                        "El administrador debe agregarlos."
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f)
        ) {
            items(
                items = productos,
                key = { it.id }
            ) { producto ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = producto.nombre,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(producto.descripcion)
                        Text("Precio: $${producto.precio}")
                        Text("Stock disponible: ${producto.stock}")

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                onAgregarCarrito(
                                    producto.id,
                                    producto.precio
                                )

                                mensaje =
                                    "${producto.nombre} agregado al carrito"
                            },
                            enabled = producto.disponible && producto.stock > 0,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (producto.disponible && producto.stock > 0) {
                                    "Agregar al carrito"
                                } else {
                                    "Sin stock"
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onVerCarritoClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ver carrito")
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver")
        }
    }
}
