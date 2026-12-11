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
import com.example.myapplication.data.remote.*

@Composable
fun AdminRecipeDosesScreen(recipeId: Long, doses: List<DoseDto>, ingredients: List<IngredienteDto>,
    add: (AddDoseRequest) -> Unit, back: () -> Unit) {
    var id by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val gold = Color(0xFFF2C14E)
    Column(Modifier.fillMaxSize().background(Color(0xFF101010)).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("DOSIFICACIÓN · RECETA #$recipeId", color = gold, style = MaterialTheme.typography.headlineSmall)
        doses.forEach { Text(it.label(), color = Color.White) }
        Text("El API actual permite añadir; no dispone de editar/eliminar relaciones. No se sobrescriben cantidades existentes.", color = Color.LightGray)
        Text("Ingredientes (ID):", color = gold)
        ingredients.forEach { Text("#${it.id} ${it.nombre}", color = Color.LightGray) }
        OutlinedTextField(id, { id = it }, label = { Text("ID ingrediente") })
        OutlinedTextField(quantity, { quantity = it }, label = { Text("Cantidad") })
        OutlinedTextField(unit, { unit = it }, label = { Text("Unidad (ml, g, unidad…)") })
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777))
        Button(onClick = {
            val ingredientId = id.toLongOrNull(); val amount = quantity.toDoubleOrNull()
            if (ingredientId == null || ingredients.none { it.id == ingredientId } || amount == null || !amount.isFinite() || amount <= 0 || unit.isBlank()) error = "Revisa ID, cantidad positiva y unidad."
            else if (doses.any { it.ingredienteId == ingredientId }) error = "El ingrediente ya pertenece a la receta."
            else { add(AddDoseRequest(ingredientId, amount, unit.trim())); error = "" }
        }) { Text("Añadir ingrediente a receta") }
        OutlinedButton(onClick = back) { Text("Volver", color = gold) }
    }
}
