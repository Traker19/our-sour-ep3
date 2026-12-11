
package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class ItemCarrito(
    val nombre: String,
    val precio: Int,
    val cantidad: Int,
    val productoId: Int = 0
)

@Composable
fun CartScreen(
    productos: List<ItemCarrito>,
    onEliminarProducto: (Int) -> Unit,
    onContinuarPedido: () -> Unit,
    onVolverClick: () -> Unit,
    onCantidadCambio: (Int, Int) -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val grisTexto = Color(0xFFBDBDBD)

    val subtotal = productos.sumOf {
        it.precio * it.cantidad
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .padding(20.dp)
    ) {
        Text(
            text = "MI CARRITO",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Revisa los productos de tu pedido.",
            color = grisTexto
        )

        Spacer(Modifier.height(20.dp))

        if (productos.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = tarjeta
                )
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = "Tu carrito está vacío.",
                        color = blanco,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Explora nuestro catálogo para agregar productos.",
                        color = grisTexto
                    )
                }
            }

            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(productos) { producto ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = tarjeta
                        )
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = producto.nombre,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = blanco
                            )

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = "Precio: $${producto.precio}",
                                color = grisTexto
                            )

                            Text(
                                text = "Cantidad: ${producto.cantidad}",
                                color = grisTexto
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "Subtotal: $${producto.precio * producto.cantidad}",
                                color = amarillo,
                                fontWeight = FontWeight.Bold
                            )

                            Row {
                                TextButton(onClick = { onCantidadCambio(producto.productoId, producto.cantidad - 1) }) { Text("−", color = amarillo) }
                                TextButton(onClick = { onCantidadCambio(producto.productoId, producto.cantidad + 1) }) { Text("+", color = amarillo) }
                            }
                            TextButton(
                                onClick = {
                                    onEliminarProducto(producto.productoId)
                                }
                            ) {
                                Text(
                                    text = "Eliminar",
                                    color = amarillo
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFF505050))

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TOTAL",
                color = blanco,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "$$subtotal",
                style = MaterialTheme.typography.titleLarge,
                color = amarillo,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onContinuarPedido,
            enabled = productos.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = amarillo,
                contentColor = fondo,
                disabledContainerColor = Color(0xFF353535),
                disabledContentColor = grisTexto
            )
        ) {
            Text(
                text = "Continuar pedido",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = amarillo
            )
        ) {
            Text("Volver a productos")
        }
    }
}
