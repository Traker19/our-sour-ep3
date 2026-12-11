package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ShippingScreen(
    subtotal: Int,
    onContinuarClick: (String, Int) -> Unit,
    onVolverClick: () -> Unit
) {
    var direccion by remember { mutableStateOf("") }
    var comuna by remember { mutableStateOf("") }
    var referencia by remember { mutableStateOf("") }

    // Se conserva la regla original de despacho simulado.
    val costoDespacho = if (subtotal >= 50000) 0 else 3500
    val total = subtotal + costoDespacho
    val datosValidos = direccion.isNotBlank() && comuna.isNotBlank()

    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val oro = Color(0xFFF2C14E)
    val blanco = Color.White
    val gris = Color(0xFFBDBDBD)
    val campos = OutlinedTextFieldDefaults.colors(
        focusedTextColor = blanco, unfocusedTextColor = blanco,
        focusedLabelColor = oro, unfocusedLabelColor = gris,
        focusedPlaceholderColor = gris, unfocusedPlaceholderColor = gris,
        focusedBorderColor = oro, unfocusedBorderColor = Color(0xFF777777),
        cursorColor = oro, focusedContainerColor = tarjeta, unfocusedContainerColor = tarjeta
    )

    Column(
        modifier = Modifier.fillMaxSize().background(fondo)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("DIRECCIÓN Y DESPACHO", style = MaterialTheme.typography.headlineSmall,
            color = oro, fontWeight = FontWeight.Bold)
        Text("Ingresa los datos para tu pedido simulado.", color = gris)

        OutlinedTextField(value = direccion, onValueChange = { direccion = it },
            label = { Text("Dirección") }, placeholder = { Text("Calle y número") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            colors = campos, shape = RoundedCornerShape(12.dp))
        OutlinedTextField(value = comuna, onValueChange = { comuna = it },
            label = { Text("Comuna") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, colors = campos, shape = RoundedCornerShape(12.dp))
        OutlinedTextField(value = referencia, onValueChange = { referencia = it },
            label = { Text("Referencia (opcional)") }, modifier = Modifier.fillMaxWidth(),
            colors = campos, shape = RoundedCornerShape(12.dp))

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = tarjeta)) {
            Column(modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("RESUMEN DEL DESPACHO", color = oro,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal productos", color = gris)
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
                Text("Despacho gratis por compras desde $50.000.",
                    color = gris, style = MaterialTheme.typography.bodySmall)
            }
        }
        Button(
            onClick = {
                val direccionCompleta = buildString {
                    append(direccion.trim())
                    append(", ")
                    append(comuna.trim())
                    if (referencia.isNotBlank()) {
                        append(" - ")
                        append(referencia.trim())
                    }
                }
                onContinuarClick(direccionCompleta, costoDespacho)
            },
            enabled = datosValidos, modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = oro, contentColor = fondo,
                disabledContainerColor = Color(0xFF353535), disabledContentColor = gris)
        ) { Text("Continuar al pago", fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = onVolverClick, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = oro),
            shape = RoundedCornerShape(12.dp)) { Text("Volver al carrito") }
    }
}
