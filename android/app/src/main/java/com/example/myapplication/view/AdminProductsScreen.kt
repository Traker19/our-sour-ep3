
package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.ProductoEntity
import com.example.myapplication.viewmodel.ProductosViewModel

@Composable
fun AdminProductsScreen(
    productosViewModel: ProductosViewModel,
    onVolverClick: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val oro = Color(0xFFF2C14E)
    val blanco = Color.White
    val gris = Color(0xFFBDBDBD)
    val campos = OutlinedTextFieldDefaults.colors(
        focusedTextColor = blanco, unfocusedTextColor = blanco,
        focusedLabelColor = oro, unfocusedLabelColor = gris,
        focusedBorderColor = oro, unfocusedBorderColor = Color(0xFF777777),
        cursorColor = oro, focusedContainerColor = tarjeta, unfocusedContainerColor = tarjeta
    )
    val productos by productosViewModel.productos
        .collectAsState(initial = emptyList())

    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var disponible by remember { mutableStateOf(true) }
    var precio by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var productoEnEdicion by remember {
        mutableStateOf<ProductoEntity?>(null)
    }
    var mensajeError by remember { mutableStateOf("") }

    fun limpiarFormulario() {
        nombre = ""
        descripcion = ""
        disponible = true
        precio = ""
        stock = ""
        productoEnEdicion = null
        mensajeError = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .padding(20.dp)
    ) {
        Text(
            text = "Gestión de productos",
            style = MaterialTheme.typography.headlineSmall,
            color = oro,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre del producto") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = campos,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(descripcion, { descripcion = it }, label = { Text("Descripción · sin alcohol") },
            modifier = Modifier.fillMaxWidth(), colors = campos, shape = RoundedCornerShape(12.dp))
        Row { Checkbox(disponible, { disponible = it }); Text("Disponible", color = blanco) }
        OutlinedTextField(
            value = precio,
            onValueChange = { precio = it },
            label = { Text("Precio en CLP") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = campos,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = stock,
            onValueChange = { stock = it },
            label = { Text("Stock disponible") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = campos,
            shape = RoundedCornerShape(12.dp)
        )

        if (mensajeError.isNotEmpty()) {
            Text(
                text = mensajeError,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                val precioNumero = precio.toIntOrNull()
                val stockNumero = stock.toIntOrNull()

                if (
                    nombre.isBlank() ||
                    precioNumero == null ||
                    precioNumero <= 0 ||
                    stockNumero == null ||
                    stockNumero < 0
                ) {
                    mensajeError = "Revisa el nombre, precio y stock."
                } else {
                    val actual = productoEnEdicion

                    if (actual == null) {
                        productosViewModel.agregarProducto(
                            nombre.trim(),
                            precioNumero,
                            stockNumero, descripcion, disponible
                        )
                    } else {
                        productosViewModel.actualizarProducto(
                            actual.copy(
                                nombre = nombre.trim(),
                                precio = precioNumero,
                                stock = stockNumero, descripcion = descripcion, disponible = disponible
                            )
                        )
                    }

                    limpiarFormulario()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = oro, contentColor = fondo),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                if (productoEnEdicion == null)
                    "Agregar producto"
                else
                    "Guardar cambios"
            )
        }

        if (productoEnEdicion != null) {
            TextButton(
                onClick = { limpiarFormulario() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = oro)
            ) {
                Text("Cancelar edición")
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = Color(0xFF505050)
        )

        Text(
            text = "Productos registrados (${productos.size})",
            style = MaterialTheme.typography.titleMedium,
            color = blanco
        )

        Spacer(Modifier.height(8.dp))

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
                        .padding(vertical = 5.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = tarjeta)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = producto.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = blanco,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text("Precio: $${producto.precio}", color = gris)
                        Text("Stock: ${producto.stock}", color = gris)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                colors = ButtonDefaults.textButtonColors(contentColor = oro),
                                onClick = {
                                    productoEnEdicion = producto
                                    nombre = producto.nombre
                                    descripcion = producto.descripcion
                                    disponible = producto.disponible
                                    precio = producto.precio.toString()
                                    stock = producto.stock.toString()
                                }
                            ) {
                                Text("Editar")
                            }

                            TextButton(
                                colors = ButtonDefaults.textButtonColors(contentColor = oro),
                                onClick = {
                                    productosViewModel.eliminarProducto(producto)

                                    if (productoEnEdicion?.id == producto.id) {
                                        limpiarFormulario()
                                    }
                                }
                            ) {
                                Text("Eliminar")
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = oro),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Volver al administrador")
        }
    }
}
