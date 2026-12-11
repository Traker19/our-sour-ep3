
package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
    onExplorarClick: () -> Unit,
    onQrClick: () -> Unit,
    onRecetasClick: () -> Unit,
    onProductosClick: () -> Unit,
    onCarritoClick: () -> Unit,
    onMisPedidosClick: () -> Unit,
    onCerrarSesionClick: () -> Unit = {}
) {

    // COLORES OUR SOUR
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val grisTexto = Color(0xFFBDBDBD)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(Modifier.height(24.dp))

        // ENCABEZADO
        Text(
            text = "OUR SOUR",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Bienvenido a OUR SOUR",
            color = blanco,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "Descubre recetas con tus ingredientes",
            color = grisTexto
        )

        Spacer(Modifier.height(28.dp))

        // SECCIÓN RECETAS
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
                    text = "DESCUBRE Y PREPARA",
                    color = amarillo,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onExplorarClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Mis ingredientes",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = onRecetasClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Explorar todas las recetas",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // SECCIÓN PRODUCTOS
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
                    text = "COMPRA EN OUR SOUR",
                    color = amarillo,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onProductosClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Catálogo de productos",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = onCarritoClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amarillo,
                        contentColor = fondo
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Ver carrito",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ESCÁNER QR
        OutlinedButton(
            onClick = onQrClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = amarillo
            )
        ) {
            Text(
                text = "Escanear QR",
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(20.dp))

        HorizontalDivider(
            color = Color(0xFF505050)
        )

        Spacer(Modifier.height(16.dp))

        OutlinedButton(onClick = onMisPedidosClick, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = amarillo)) { Text("Mis pedidos") }
        Spacer(Modifier.height(8.dp))
        // CERRAR SESIÓN
        OutlinedButton(
            onClick = onCerrarSesionClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color(0xFFFF7777)
            )
        ) {
            Text("Cerrar sesión")
        }

        Spacer(Modifier.height(24.dp))
    }
}
