package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class RecetaAdmin(
    val id: Int,
    val nombre: String,
    val ingredientes: String,
    val preparacion: String
)

@Composable
fun AdminRecipesScreen(
    recetas: List<RecetaAdmin>,
    onGuardarReceta: (RecetaAdmin) -> Unit,
    onEliminarReceta: (Int) -> Unit,
    onDosificacion: (Int) -> Unit,
    onVolverClick: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)

    var recetaEditando by remember { mutableStateOf<RecetaAdmin?>(null) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var nombre by remember { mutableStateOf("") }
    var ingredientes by remember { mutableStateOf("") }
    var preparacion by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    fun abrirFormulario(receta: RecetaAdmin?) {
        recetaEditando = receta
        nombre = receta?.nombre.orEmpty()
        ingredientes = receta?.ingredientes.orEmpty()
        preparacion = receta?.preparacion.orEmpty()
        error = ""
        mostrarFormulario = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .padding(20.dp)
    ) {
        Text(
            "GESTIONAR RECETAS",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { abrirFormulario(null) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = amarillo,
                contentColor = fondo
            )
        ) {
            Text("Agregar receta")
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(recetas, key = { it.id }) { receta ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = tarjeta
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            receta.nombre,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Descripción: ${receta.ingredientes}",
                            color = Color.LightGray
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "Preparación: ${receta.preparacion}",
                            color = Color.LightGray
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = { onDosificacion(receta.id) }) { Text("Dosificación", color = amarillo) }
                            TextButton(
                                onClick = { abrirFormulario(receta) }
                            ) {
                                Text("Editar", color = amarillo)
                            }

                            TextButton(
                                onClick = {
                                    onEliminarReceta(receta.id)
                                }
                            ) {
                                Text(
                                    "Eliminar",
                                    color = Color(0xFFFF7777)
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver al administrador", color = amarillo)
        }
    }

    if (mostrarFormulario) {
        AlertDialog(
            onDismissRequest = {
                mostrarFormulario = false
            },
            title = {
                Text(
                    if (recetaEditando == null)
                        "Agregar receta"
                    else
                        "Editar receta"
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre") },
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = ingredientes,
                        onValueChange = { ingredientes = it },
                        label = { Text("Descripción (no cambia dosificación)") },
                        minLines = 2
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = preparacion,
                        onValueChange = { preparacion = it },
                        label = { Text("Preparación") },
                        minLines = 2
                    )

                    if (error.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (
                            nombre.isBlank() ||
                            ingredientes.isBlank() ||
                            preparacion.isBlank()
                        ) {
                            error = "Completa todos los campos."
                        } else {
                            onGuardarReceta(
                                RecetaAdmin(
                                    id = recetaEditando?.id
                                        ?: ((recetas.maxOfOrNull { it.id } ?: 0) + 1),
                                    nombre = nombre.trim(),
                                    ingredientes = ingredientes.trim(),
                                    preparacion = preparacion.trim()
                                )
                            )
                            mostrarFormulario = false
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarFormulario = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
