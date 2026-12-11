
package com.example.myapplication.view

import android.util.Patterns
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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

@Composable
fun LoginScreen(
    auth: com.example.myapplication.data.remote.AuthRepository,
    onRegistroClick: () -> Unit,
    onLoginSuccess: (String) -> Unit
) {

    val scope = rememberCoroutineScope()
    var autenticando by remember { mutableStateOf(true) }
    var errorRestauracion by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        try { auth.restore()?.let { onLoginSuccess(it.rol) } }
        catch (e: Exception) { errorRestauracion = com.example.myapplication.data.remote.apiError(e) }
        finally { autenticando = false }
    }

    // COLORES DEL DISEÑO OUR SOUR
    val fondoNegro = Color(0xFF101010)
    val grisTarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val grisTexto = Color(0xFFBDBDBD)

    // DATOS DEL LOGIN
    var correo by remember {
        mutableStateOf("")
    }

    var contrasena by remember {
        mutableStateOf("")
    }

    var mensajeError by remember {
        mutableStateOf("")
    }

    // COLORES DE LOS CAMPOS DE TEXTO
    val coloresCampo = OutlinedTextFieldDefaults.colors(
        focusedTextColor = blanco,
        unfocusedTextColor = blanco,

        focusedContainerColor = grisTarjeta,
        unfocusedContainerColor = grisTarjeta,

        focusedBorderColor = amarillo,
        unfocusedBorderColor = Color(0xFF666666),

        focusedLabelColor = amarillo,
        unfocusedLabelColor = grisTexto,

        cursorColor = amarillo
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondoNegro)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // LOGO / NOMBRE DE LA APLICACIÓN
        Text(
            text = "OUR SOUR",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = amarillo
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Inicia sesión para continuar",
            color = blanco
        )

        Spacer(Modifier.height(28.dp))

        // CAMPO CORREO
        OutlinedTextField(
            value = correo,
            onValueChange = {
                correo = it
                mensajeError = ""
            },
            label = {
                Text("Correo electrónico")
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            colors = coloresCampo,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        // CAMPO CONTRASEÑA
        OutlinedTextField(
            value = contrasena,
            onValueChange = {
                contrasena = it
                mensajeError = ""
            },
            label = {
                Text("Contraseña")
            },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            colors = coloresCampo,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // MENSAJE DE ERROR
        if (mensajeError.isNotEmpty() || errorRestauracion.isNotEmpty()) {

            Spacer(Modifier.height(12.dp))

            Text(
                text = mensajeError.ifEmpty { errorRestauracion },
                color = Color(0xFFFF7777)
            )
        }

        Spacer(Modifier.height(20.dp))

        // BOTÓN INICIAR SESIÓN
        Button(
            enabled = !autenticando,
            onClick = {

                val correoIngresado = correo.trim().lowercase()

                when {

                    correoIngresado.isEmpty() -> {
                        mensajeError = "Debes ingresar tu correo."
                    }

                    contrasena.isEmpty() -> {
                        mensajeError = "Debes ingresar tu contraseña."
                    }

                    !Patterns.EMAIL_ADDRESS
                        .matcher(correoIngresado)
                        .matches() -> {

                        mensajeError = "Ingresa un correo válido."
                    }

                    else -> {
                        autenticando = true
                        scope.launch {
                            try {
                                val session = auth.login(correoIngresado, contrasena)
                                contrasena = ""
                                onLoginSuccess(session.rol)
                            } catch (e: Exception) {
                                mensajeError = com.example.myapplication.data.remote.apiError(e)
                            } finally { autenticando = false }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = amarillo,
                contentColor = fondoNegro
            )
        ) {

            Text(
                text = "Iniciar sesión",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = onRegistroClick) {
            Text("¿No tienes cuenta? Regístrate", color = amarillo)
        }

        Spacer(Modifier.height(24.dp))

        HorizontalDivider(
            color = Color(0xFF505050)
        )

        Spacer(Modifier.height(16.dp))

        Text("Demo académica: datos ficticios, bebidas sin alcohol y pago simulado.", color = grisTexto)
    }
}
