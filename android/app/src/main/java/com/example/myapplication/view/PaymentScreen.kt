package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PaymentScreen(
    subtotal: Int,
    costoDespacho: Int,
    direccion: String,
    onPagoExitoso: () -> Unit,
    onVolverClick: () -> Unit,
    onPagoRechazado: () -> Unit,
    procesando: Boolean = false,
    incierto: Boolean = false,
    onMisPedidos: () -> Unit
) {
    var metodoPago by remember { mutableStateOf("Tarjeta de prueba") }
    var mostrarError by remember { mutableStateOf(false) }
    val total = subtotal + costoDespacho
    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val oro = Color(0xFFF2C14E)
    val blanco = Color.White
    val gris = Color(0xFFBDBDBD)

    Column(
        modifier = Modifier.fillMaxSize().background(fondo)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("PAGO SIMULADO", color = oro, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineSmall)
        Text("Esta pantalla utiliza datos ficticios. No se realizarán cobros reales.", color = gris)

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = tarjeta)) {
            Column(modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("RESUMEN DEL PEDIDO", color = oro,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Dirección: $direccion", color = gris)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", color = gris)
                    Text("$$subtotal", color = blanco)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Despacho", color = gris)
                    Text(if (costoDespacho == 0) "Gratis" else "$$costoDespacho", color = blanco)
                }
                HorizontalDivider(color = Color(0xFF505050))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", color = blanco, fontWeight = FontWeight.Bold)
                    Text("$$total", color = oro, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        Text("MÉTODO DE PAGO", color = oro, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium)
        listOf("Tarjeta de prueba", "Transferencia simulada").forEach { metodo ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = metodoPago == metodo, onClick = { metodoPago = metodo },
                    colors = RadioButtonDefaults.colors(selectedColor = oro, unselectedColor = gris))
                TextButton(onClick = { metodoPago = metodo },
                    colors = ButtonDefaults.textButtonColors(contentColor = blanco)) {
                    Text(metodo)
                }
            }
        }
        if (mostrarError) {
            Text("Pago rechazado (simulación). Intenta nuevamente.",
                color = Color(0xFFFF7777))
        }
        Button(enabled = !procesando && !incierto, onClick = { mostrarError = false; onPagoExitoso() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = oro, contentColor = fondo)) {
            Text("Simular pago exitoso", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(enabled = !procesando && !incierto, onClick = { mostrarError = true; onPagoRechazado() },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = oro)) {
            Text("Simular pago rechazado")
        }
        if (procesando) Text("Procesando pedido en servidor…", color = oro)
        if (incierto) Text("Resultado de red incierto. Revisa Mis pedidos antes de volver a comprar.", color = oro)
        TextButton(onClick = onMisPedidos) { Text("Mis pedidos", color = oro) }
        TextButton(enabled = !procesando, onClick = onVolverClick, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColors(contentColor = oro)) {
            Text("Volver al despacho")
        }
    }
}
