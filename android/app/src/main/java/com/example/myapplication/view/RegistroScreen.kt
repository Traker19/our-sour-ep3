package com.example.myapplication.view

import android.util.Patterns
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.UsuarioDao
import com.example.myapplication.data.local.UsuarioEntity
import com.example.myapplication.data.local.SeguridadLocal
import kotlinx.coroutines.launch

@Composable
fun RegistroScreen(
    auth: com.example.myapplication.data.remote.AuthRepository,
    onVolver: () -> Unit,
    onRegistroExitoso: () -> Unit
) {
    val fondo = Color(0xFF101010)
    val amarillo = Color(0xFFF2C14E)
    val gris = Color(0xFF292929)
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var guardando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val colores = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedContainerColor = gris,
        unfocusedContainerColor = gris,
        focusedBorderColor = amarillo,
        unfocusedBorderColor = Color.Gray,
        focusedLabelColor = amarillo,
        unfocusedLabelColor = Color.LightGray,
        cursorColor = amarillo
    )

    Column(
        modifier = Modifier.fillMaxSize().background(fondo)
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("CREAR CUENTA", color = amarillo,
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Registro de cliente", color = Color.White)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(nombre, { nombre = it; mensaje = "" }, label = { Text("Nombre") },
            singleLine = true, colors = colores, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(correo, { correo = it; mensaje = "" }, label = { Text("Correo electrónico") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true,
            colors = colores, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(contrasena, { contrasena = it; mensaje = "" }, label = { Text("Contraseña") },
            visualTransformation = PasswordVisualTransformation(), singleLine = true,
            colors = colores, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(confirmacion, { confirmacion = it; mensaje = "" }, label = { Text("Confirmar contraseña") },
            visualTransformation = PasswordVisualTransformation(), singleLine = true,
            colors = colores, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        if (mensaje.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(mensaje, color = Color(0xFFFF7777))
        }
        Spacer(Modifier.height(20.dp))
        Button(
            enabled = !guardando,
            onClick = {
                val email = correo.trim().lowercase()
                mensaje = when {
                    nombre.isBlank() -> "Ingresa tu nombre."
                    !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Ingresa un correo válido."
                    contrasena.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
                    contrasena != confirmacion -> "Las contraseñas no coinciden."
                    else -> ""
                }
                if (mensaje.isEmpty()) {
                    guardando = true
                    scope.launch {
                        try {
                            auth.register(nombre, email, contrasena)
                            contrasena = ""
                            confirmacion = ""
                            onRegistroExitoso()
                        } catch (e: Exception) {
                            mensaje = com.example.myapplication.data.remote.apiError(e)
                        } finally {
                            guardando = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = amarillo, contentColor = fondo),
            shape = RoundedCornerShape(12.dp)
        ) { Text(if (guardando) "Guardando..." else "Crear cuenta", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onVolver) { Text("Volver a iniciar sesión", color = amarillo) }
    }
}
