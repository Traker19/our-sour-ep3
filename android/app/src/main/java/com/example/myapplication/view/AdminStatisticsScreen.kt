package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.EstadisticaReceta

@Composable
fun AdminStatisticsScreen(
    totalRecetas: Int,
    totalProductos: Int,
    productosStockBajo: Int,
    totalConsultas: Int,
    estadisticasRecetas: List<EstadisticaReceta>,
    metricas: com.example.myapplication.data.remote.MetricsDto?,
    onVolverClick: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val gris = Color(0xFFBDBDBD)

    val maxConsultas = (
            estadisticasRecetas.maxOfOrNull {
                it.totalConsultas
            } ?: 0
            ).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "ESTADÍSTICAS",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Resumen de actividad de OUR SOUR",
            color = gris
        )

        Spacer(Modifier.height(24.dp))
        metricas?.let { data ->
            Text("INGREDIENTES MÁS SELECCIONADOS", color = amarillo)
            data.ingredientesMasSeleccionados.forEach { Text("#${it.ingredienteId} ${it.nombre}: ${it.selecciones}", color = blanco) }
            Spacer(Modifier.height(12.dp))
            Text("COMBINACIONES FRECUENTES (IDs)", color = amarillo)
            data.combinacionesFrecuentes.forEach { Text("${it.ingredientes}: ${it.busquedas} búsquedas", color = blanco) }
            Spacer(Modifier.height(12.dp))
            Text("TENDENCIAS DE BÚSQUEDA", color = amarillo)
            data.tendencias.forEach { Text("${it.fecha}: ${it.busquedas}", color = blanco) }
            Spacer(Modifier.height(24.dp))
        }


        EstadisticaTarjeta(
            titulo = "Recetas registradas",
            valor = totalRecetas.toString(),
            tarjeta = tarjeta,
            amarillo = amarillo
        )

        Spacer(Modifier.height(12.dp))

        EstadisticaTarjeta(
            titulo = "Productos registrados",
            valor = totalProductos.toString(),
            tarjeta = tarjeta,
            amarillo = amarillo
        )

        Spacer(Modifier.height(12.dp))

        EstadisticaTarjeta(
            titulo = "Productos con stock bajo",
            valor = productosStockBajo.toString(),
            tarjeta = tarjeta,
            amarillo = amarillo
        )

        Spacer(Modifier.height(12.dp))

        EstadisticaTarjeta(
            titulo = "Consultas de recetas",
            valor = totalConsultas.toString(),
            tarjeta = tarjeta,
            amarillo = amarillo
        )

        Spacer(Modifier.height(28.dp))

        Text(
            text = "RECETAS MÁS CONSULTADAS",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(16.dp))

        if (estadisticasRecetas.isEmpty()) {
            Text(
                text = "Todavía no hay recetas registradas.",
                color = gris
            )
        } else {
            estadisticasRecetas.forEach { estadistica ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = tarjeta
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = estadistica.nombre,
                            color = blanco,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "${estadistica.totalConsultas} consultas",
                            color = gris
                        )

                        Spacer(Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = {
                                estadistica.totalConsultas.toFloat() /
                                        maxConsultas.toFloat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp),
                            color = amarillo,
                            trackColor = Color(0xFF454545)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = amarillo
            )
        ) {
            Text("Volver al administrador")
        }
    }
}

@Composable
private fun EstadisticaTarjeta(
    titulo: String,
    valor: String,
    tarjeta: Color,
    amarillo: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = tarjeta
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Text(
                text = titulo,
                color = Color.LightGray
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = amarillo
            )
        }
    }
}
