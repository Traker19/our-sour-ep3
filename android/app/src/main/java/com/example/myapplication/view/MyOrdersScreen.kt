package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.remote.OrderDto

@Composable
fun MyOrdersScreen(orders: List<OrderDto>, refresh: () -> Unit, back: () -> Unit) {
    val gold = Color(0xFFF2C14E)
    Column(Modifier.fillMaxSize().background(Color(0xFF101010)).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("MIS PEDIDOS · DEMO", color = gold, style = MaterialTheme.typography.headlineSmall)
        Text("Pagos simulados, sin cobros reales.", color = Color.LightGray)
        OutlinedButton(onClick = refresh) { Text("Actualizar", color = gold) }
        if (orders.isEmpty()) Text("Sin pedidos recibidos del servidor.", color = Color.White)
        orders.forEach { order ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF292929)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Pedido #${order.pedidoId} · ${order.estado}", color = gold)
                    Text("${order.fecha} · ${order.direccion}", color = Color.White)
                    Text("Subtotal $${order.subtotal} · Despacho $${order.costoDespacho} · Total $${order.total}", color = Color.White)
                    order.detalles.forEach { Text("Producto #${it.productoId} ${it.nombreProducto.orEmpty()} × ${it.cantidad} · $${it.subtotal}", color = Color.LightGray) }
                }
            }
        }
        OutlinedButton(onClick = back) { Text("Volver", color = gold) }
    }
}
