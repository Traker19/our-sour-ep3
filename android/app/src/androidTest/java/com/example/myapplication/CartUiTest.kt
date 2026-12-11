package com.example.myapplication

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.view.CartScreen
import com.example.myapplication.view.ItemCarrito
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real Compose UI checks with a fictitious non-alcoholic product, no purchase. */
@RunWith(AndroidJUnit4::class)
class CartUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun quantityControlsAndRemovalKeepDisplayedTotalsConsistent() {
        val items = mutableStateOf(listOf(ItemCarrito("Base ficticia SIN ALCOHOL", 10000, 1, 42)))
        var continued = 0
        compose.setContent {
            MyApplicationTheme {
                CartScreen(items.value,
                    onEliminarProducto = { id -> items.value = items.value.filterNot { it.productoId == id } },
                    onContinuarPedido = { continued++ },
                    onVolverClick = {},
                    onCantidadCambio = { id, quantity ->
                        items.value = items.value.map { if (it.productoId == id) it.copy(cantidad = quantity) else it }
                    })
            }
        }
        compose.onNodeWithText("Cantidad: 1").assertIsDisplayed()
        compose.onNodeWithText("+").performClick()
        compose.onNodeWithText("Cantidad: 2").assertIsDisplayed()
        compose.onNodeWithText("Subtotal: $20000").assertIsDisplayed()
        compose.onNodeWithText("−").performClick()
        compose.onNodeWithText("Cantidad: 1").assertIsDisplayed()
        compose.onNodeWithText("Subtotal: $10000").assertIsDisplayed()
        compose.onNodeWithText("Continuar pedido").performClick()
        compose.runOnIdle { assertEquals(1, continued) }
        compose.onNodeWithText("Eliminar").performClick()
        compose.onNodeWithText("Tu carrito está vacío.").assertIsDisplayed()
        compose.onNodeWithText("Continuar pedido").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, continued); assertEquals(0, items.value.size) }
    }
}
