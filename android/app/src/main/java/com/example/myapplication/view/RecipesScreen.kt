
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
import com.example.myapplication.data.local.RecetaEntity

@Composable
fun RecipesScreen(
    recomendaciones: List<com.example.myapplication.data.remote.RecommendationDto>,
    onVerDetalleClick: (String) -> Unit,
    onVolverClick: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val grisTexto = Color(0xFFBDBDBD)

    val recetasOrdenadas = recomendaciones

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .padding(20.dp)
    ) {
        Text(
            text = "RECETAS RECOMENDADAS",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Descubre preparaciones según tus ingredientes disponibles.",
            color = grisTexto
        )

        Spacer(Modifier.height(20.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (recetasOrdenadas.isEmpty()) {
                item {
                    Text(
                        text = "Todavía no hay recetas disponibles.",
                        color = grisTexto
                    )
                }
            }

            items(
                items = recetasOrdenadas,
                key = { it.recetaId }
            ) { receta ->
                val porcentaje = receta.porcentajeCoincidencia.toInt()
                val ingredientes = receta.dosificacion.map { it.label() }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = tarjeta
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = receta.nombreReceta,
                            style = MaterialTheme.typography.titleLarge,
                            color = blanco,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Consulta los ingredientes y la preparación de esta receta.",
                            color = grisTexto
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Compatibilidad: $porcentaje%",
                            color = amarillo,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { porcentaje / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = amarillo,
                            trackColor = Color(0xFF454545)
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Ingredientes necesarios:",
                            color = blanco,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = ingredientes.joinToString(", "),
                            color = grisTexto
                        )

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                onVerDetalleClick(receta.recetaId.toString())
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = amarillo,
                                contentColor = fondo
                            )
                        ) {
                            Text(
                                text = "Ver receta",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = amarillo
            )
        ) {
            Text("Volver")
        }
    }
}
