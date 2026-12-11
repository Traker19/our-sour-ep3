package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.RecetaEntity

@Composable
fun RecipeDetailScreen(
    nombreReceta: String,
    receta: RecetaEntity?,
    onProductosClick: () -> Unit,
    dosificacion: List<com.example.myapplication.data.remote.DoseDto>,
    faltantes: List<com.example.myapplication.data.remote.DoseDto>,
    onAgregarCarritoClick: (List<Long>) -> Unit = {},
    onVolverClick: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val grisTexto = Color(0xFFBDBDBD)

    val ingredientes = dosificacion.map { it.label() }
    val productosFaltantes = faltantes.mapNotNull { it.productoId }.distinct()

    // Pasos de preparación provenientes de Room
    val preparacion = receta?.preparacion
        ?.lines()
        ?.flatMap { linea ->
            linea.split(";")
        }
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "DETALLE DE RECETA",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Consulta los ingredientes y la preparación.",
            color = grisTexto
        )

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = tarjeta
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    text = receta?.nombre ?: nombreReceta,
                    style = MaterialTheme.typography.headlineSmall,
                    color = blanco,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(18.dp))

                HorizontalDivider(
                    color = Color(0xFF505050)
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "DOSIFICACIÓN · ${dosificacion.size} ingredientes",
                    color = amarillo,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                if (ingredientes.isEmpty()) {
                    Text(
                        text = "No hay ingredientes registrados.",
                        color = grisTexto
                    )
                } else {
                    ingredientes.forEach { ingrediente ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            Text(
                                text = "•",
                                color = amarillo
                            )

                            Spacer(Modifier.width(10.dp))

                            Text(
                                text = ingrediente,
                                color = blanco
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                HorizontalDivider(
                    color = Color(0xFF505050)
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "PREPARACIÓN",
                    color = amarillo,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                if (preparacion.isEmpty()) {
                    Text(
                        text = "No hay instrucciones disponibles para esta receta.",
                        color = grisTexto
                    )
                } else {
                    preparacion.forEachIndexed { indice, paso ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp)
                        ) {
                            Text(
                                text = "${indice + 1}.",
                                color = amarillo,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.width(10.dp))

                            Text(
                                text = paso,
                                color = blanco
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("FALTANTES", color = amarillo, fontWeight = FontWeight.Bold)
        if (faltantes.isEmpty()) Text("No faltan ingredientes de tu selección.", color = blanco)
        faltantes.forEach { Text(it.label(), color = blanco) }
        Text("Solo los faltantes con producto asociado se agregan al carrito.", color = grisTexto)
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                onAgregarCarritoClick(productosFaltantes)
            },
            enabled = productosFaltantes.isNotEmpty(),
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
                text = "Agregar productos faltantes al carrito",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onProductosClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = amarillo
            )
        ) {
            Text("Ver productos")
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = blanco
            )
        ) {
            Text("Volver a recetas")
        }
    }
}
