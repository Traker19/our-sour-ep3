package com.example.myapplication

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.local.OurSourDatabase
import com.example.myapplication.data.local.RoomCache
import com.example.myapplication.data.remote.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import java.util.UUID

/** Explicit opt-in: actual emulator -> Retrofit -> local demo backend -> isolated MySQL.
 * Never uses private credentials, a real payment, or the app's session/database.
 */
@RunWith(AndroidJUnit4::class)
class LiveBackendTest {
    @Test fun fictitiousClientCompletesRemoteRecommendationAndSimulatedOrder() = runBlocking<Unit> {
        assumeTrue("Requires the isolated EP3 backend", InstrumentationRegistry.getArguments().getString("liveEp3") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, OurSourDatabase::class.java).build()
        try {
            val session = MemorySession()
            val api = ApiClient.create(BuildConfig.API_BASE_URL, session)
            val repository = AppRepository(api, RoomCache(database.apiCacheDao()))
            val auth = AuthRepository(api, session)
            val email = "android.ep3.${UUID.randomUUID()}@example.test"
            auth.register("Android Emulador Ficticio", email, "DemoCliente2026!")
            val user = auth.login(email, "DemoCliente2026!")
            assertEquals("CLIENTE", user.rol)
            assertEquals(user.id, auth.restore()?.id)
            val ingredients = repository.refreshIngredients()
            assertTrue(ingredients.isNotEmpty())
            assertTrue(ingredients.all { it.id > 0 && it.clasificacion.isNotBlank() })
            val recommendations = repository.recommend(ingredients.filter { it.disponible }.map { it.id })
            assertTrue(recommendations.isNotEmpty())
            assertTrue(recommendations.all { it.porcentajeCoincidencia == 100.0 })
            val recipe = recommendations.first { it.dosificacion.size > 1 && it.dosificacion.any { d -> d.productoId != null } }
            val ordinary = recipe.dosificacion.first { it.productoId == null }.ingredienteId
            repository.saveSelection(user.id, listOf(ordinary, ordinary))
            assertEquals(listOf(ordinary), repository.selection(user.id))
            assertTrue(repository.selection(user.id + 999999).isEmpty())
            val partial = repository.recommend(repository.selection(user.id)).first { it.recetaId == recipe.recetaId }
            assertTrue(partial.porcentajeCoincidencia > 0 && partial.porcentajeCoincidencia < 100)
            assertTrue(partial.faltantesDetalle.isNotEmpty())
            val productId = partial.missingProductIds().first()
            assertTrue(partial.dosificacion.all { it.cantidad > 0 && it.unidad.isNotBlank() })
            val doses = api.recipeIngredients(recipe.recetaId).map { it.dose() }
            assertTrue(doses.any { it.productoId == productId })
            assertEquals(recipe.recetaId, api.recipe(recipe.recetaId).id)
            api.viewRecipe(recipe.recetaId)
            val products = repository.refreshProducts()
            val product = products.first { it.id == productId }
            assertTrue(product.nombre.contains("SIN ALCOHOL", ignoreCase = true))
            assertTrue(product.stock >= 2)
            assertEquals(product.stock, repository.cachedProducts().first { it.id == productId }.stock)
            val beforeOrders = api.orders().size
            try {
                repository.order(listOf(OrderLine(productId, 2)), "Calle Ficticia Android 123, Comuna Demo", false)
                fail("A rejected simulated payment must not succeed")
            } catch (error: HttpException) { assertEquals(400, error.code()) }
            assertEquals(beforeOrders, api.orders().size)
            assertEquals(product.stock, repository.refreshProducts().first { it.id == productId }.stock)
            val order = repository.order(listOf(OrderLine(productId, 2)), "Calle Ficticia Android 123, Comuna Demo", true)
            assertTrue(order.pedidoId > 0)
            assertEquals("CONFIRMADO", order.estado)
            assertEquals(user.id, order.usuarioId)
            assertEquals(product.precio * 2, order.subtotal, 0.001)
            assertEquals(if (order.subtotal >= 50000) 0.0 else 3500.0, order.costoDespacho, 0.001)
            assertEquals(order.subtotal + order.costoDespacho, order.total, 0.001)
            assertEquals(beforeOrders + 1, api.orders().size)
            assertTrue(api.orders().any { it.pedidoId == order.pedidoId })
            assertEquals(product.stock - 2, repository.refreshProducts().first { it.id == productId }.stock)
            try { api.metrics(); fail("Client must not read admin metrics") }
            catch (error: HttpException) { assertEquals(403, error.code()) }
            session.clear()
            assertNull(session.read())
            val admin = auth.login("demo.admin@example.test", "DemoAdmin2026!")
            assertEquals("ADMIN", admin.rol)
            val metrics = api.metrics()
            assertTrue(metrics.ingredientesMasSeleccionados.isNotEmpty())
            assertTrue(metrics.combinacionesFrecuentes.isNotEmpty())
            assertTrue(metrics.recetasMasConsultadas.any { it.recetaId == recipe.recetaId })
            assertTrue(metrics.tendencias.isNotEmpty())
            android.util.Log.i("EP3Live", "PASS demo email=$email userId=${user.id} orderId=${order.pedidoId} productId=$productId")
        } finally { database.close() }
    }
}
