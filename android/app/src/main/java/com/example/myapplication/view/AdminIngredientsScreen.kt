package com.example.myapplication.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.remote.IngredienteDto

@Composable
fun AdminIngredientsScreen(items: List<IngredienteDto>, save: (IngredienteDto) -> Unit,
    delete: (Long) -> Unit, back: () -> Unit) {
    var editing by remember { mutableStateOf<IngredienteDto?>(null) }
    var name by remember { mutableStateOf("") }
    var classification by remember { mutableStateOf("OTRO") }
    var product by remember { mutableStateOf("") }
    var available by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    val gold = Color(0xFFF2C14E)
    Column(Modifier.fillMaxSize().background(Color(0xFF101010)).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("GESTIONAR INGREDIENTES", color = gold, style = MaterialTheme.typography.headlineSmall)
        Text("Catálogo académico ficticio, exclusivamente sin alcohol.", color = Color.LightGray)
        OutlinedTextField(name, { name = it }, label = { Text("Nombre") })
        Text("Clasificación: $classification", color = Color.White)
        listOf("OUR_SOUR", "FRUTA", "JUGO", "MIXER", "OTRO").forEach { value ->
            TextButton(onClick = { classification = value }) { Text(if (classification == value) "✓ $value" else value, color = gold) }
        }
        OutlinedTextField(product, { product = it }, label = { Text("ID producto asociado (opcional)") })
        Row { Checkbox(available, { available = it }); Text("Disponible", color = Color.White) }
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777))
        Button(onClick = {
            val productId = product.toLongOrNull()
            if (name.isBlank() || (product.isNotBlank() && (productId == null || productId <= 0))) error = "Revisa nombre e ID de producto."
            else {
                save(IngredienteDto(editing?.id ?: 0, name.trim(), available, classification, productId))
                editing = null; name = ""; product = ""; error = ""
            }
        }) { Text(if (editing == null) "Crear ingrediente" else "Guardar cambios") }
        items.forEach { item ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF292929))) {
                Column(Modifier.padding(14.dp)) {
                    Text("#${item.id} ${item.nombre}", color = gold)
                    Text("Producto: ${item.productoId ?: "sin asociación"} · disponible: ${item.disponible}", color = Color.White)
                    Row {
                        TextButton(onClick = { editing = item; name = item.nombre; classification = item.clasificacion; product = item.productoId?.toString().orEmpty(); available = item.disponible }) { Text("Editar", color = gold) }
                        TextButton(onClick = { delete(item.id) }) { Text("Eliminar", color = Color(0xFFFF7777)) }
                    }
                }
            }
        }
        OutlinedButton(onClick = back) { Text("Volver", color = gold) }
    }
}
