
package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AdminHomeScreen(
    onGestionarProductosClick: () -> Unit = {},
    onGestionarRecetasClick: () -> Unit = {},
    onEstadisticasClick: () -> Unit = {},
    onIngredientesClick: () -> Unit,
    onCerrarSesionClick: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val gris = Color(0xFFBDBDBD)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        Text(
            text = "OUR SOUR",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Panel del Administrador",
            style = MaterialTheme.typography.titleLarge,
            color = blanco
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Bienvenido al equipo Our Sour",
            color = gris
        )

        Spacer(Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = tarjeta
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Gestión del catálogo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amarillo
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Administra los productos y recetas del catálogo.",
                    color = gris
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = onGestionarProductosClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    )
                ) {
                    Text(
                        text = "Gestionar productos",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onGestionarRecetasClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    )
                ) {
                    Text(
                        text = "Gestionar recetas",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = tarjeta
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Estadísticas y tendencias",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amarillo
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Consulta las estadísticas de búsqueda de recetas.",
                    color = gris
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = onEstadisticasClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    )
                ) {
                    Text(
                        text = "Ver estadísticas",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        HorizontalDivider(
            color = Color(0xFF505050)
        )

        Spacer(Modifier.height(20.dp))

        OutlinedButton(
            onClick = onIngredientesClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = amarillo)
        ) { Text("Gestionar ingredientes") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onCerrarSesionClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color(0xFFFF7777)
            )
        ) {
            Text("Cerrar sesión")
        }
    }
}
