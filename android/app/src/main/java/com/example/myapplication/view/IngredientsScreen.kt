
package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.viewmodel.IngredientesViewModel

@Composable
fun IngredientsScreen(
    ingredientes: List<com.example.myapplication.data.remote.IngredienteDto>,
    onBuscarRecetasClick: (List<Long>) -> Unit,
    onVolverClick: () -> Unit,
    ingredientesSeleccionados: List<Long> = emptyList(),
    onSeleccionCambio: (List<Long>) -> Unit = {}
) {
    // PALETA OUR SOUR
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val grisTexto = Color(0xFFBDBDBD)

    // LA SELECCIÓN SE CONSERVA EN MAINACTIVITY
    val seleccionados = ingredientesSeleccionados

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "MIS INGREDIENTES",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Selecciona lo que tienes en casa para descubrir recetas.",
            color = grisTexto
        )

        Spacer(Modifier.height(20.dp))

        // LISTA DE INGREDIENTES
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            ingredientes.forEach { ingrediente ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = tarjeta
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ingrediente.id in seleccionados,
                            enabled = ingrediente.disponible || ingrediente.id in seleccionados,
                            onCheckedChange = { marcado ->

                                val nuevaSeleccion =
                                    seleccionados.toMutableList()

                                if (marcado) {
                                    if (ingrediente.id !in nuevaSeleccion) {
                                        nuevaSeleccion.add(ingrediente.id)
                                    }
                                } else {
                                    nuevaSeleccion.remove(ingrediente.id)
                                }

                                onSeleccionCambio(nuevaSeleccion)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = amarillo,
                                uncheckedColor = grisTexto,
                                checkmarkColor = fondo
                            )
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = "#${ingrediente.id} ${ingrediente.nombre}" + if (ingrediente.disponible) "" else " (no disponible)",
                            color = blanco,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // RESUMEN DE SELECCIÓN
        Text(
            text = "${seleccionados.size} ingredientes seleccionados",
            color = blanco,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(12.dp))

        // BUSCAR RECETAS
        Button(
            onClick = {
                onBuscarRecetasClick(seleccionados)
            },
            enabled = seleccionados.isNotEmpty(),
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
                text = "Buscar recetas con mis ingredientes",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))

        // VOLVER AL HOME
        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = amarillo
            )
        ) {
            Text("Volver al inicio")
        }
    }
}
