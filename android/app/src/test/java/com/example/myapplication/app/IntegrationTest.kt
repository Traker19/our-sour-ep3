package com.example.myapplication.app

import com.example.myapplication.data.remote.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class IntegrationTest {
    @Test fun administrativeEditRetainsServerConcurrencyVersion() {
        val gson = com.google.gson.Gson()
        val response = """{"id":42,"nombre":"Base ficticia sin alcohol","precio":1200,"stock":8,"disponible":true,"version":7}"""
        val product = gson.fromJson(response, ProductDto::class.java)
        val update = product.copy(stock = 9)
        val payload = gson.toJsonTree(update).asJsonObject
        assertEquals("Administrative edit must carry the version originally read", 7L, payload.get("version")?.asLong)
    }
    @Test fun loginUsesServerRoleAndProtectedCallsSendBearer() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val session = MemorySession()
            val api = ApiClient.create(server.url("/").toString(), session)
            server.enqueue(MockResponse().setBody("""{"token":"test-token","tipo":"Bearer","id":7,"nombre":"Ficticio","correo":"persona@example.test","rol":"CLIENTE"}"""))
            val auth = AuthRepository(api, session)
            assertEquals("CLIENTE", auth.login("persona@example.test", "not-a-real-password").rol)
            assertEquals("/api/auth/login", server.takeRequest().path)
            server.enqueue(MockResponse().setBody("[]"))
            api.ingredientes()
            assertEquals("Bearer test-token", server.takeRequest().getHeader("Authorization"))
        } finally { server.shutdown() }
    }
    @Test fun recommendationUsesIdsAndExplicitProductAssociation() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val api = ApiClient.create(server.url("/").toString(), MemorySession())
            val repository = AppRepository(api, MemoryCache())
            server.enqueue(MockResponse().setBody("""[{"recetaId":21,"nombreReceta":"Limonada ficticia","porcentajeCoincidencia":50,"faltantes":["Base"],"faltantesDetalle":[{"ingredienteId":9,"nombre":"Base","cantidad":30,"unidad":"ml","productoId":42}],"dosificacion":[{"ingredienteId":9,"nombre":"Base","cantidad":30,"unidad":"ml","productoId":42}]}]"""))
            val result = repository.recommend(listOf(3L, 3L, 2L))
            assertEquals("{\"ingredientes\":[2,3]}", server.takeRequest().body.readUtf8())
            assertEquals(listOf(42L), result.single().missingProductIds())
            assertEquals(30.0, result.single().dosificacion.single().cantidad, 0.0)
        } finally { server.shutdown() }
    }
    @Test fun frequentSelectionIsIsolatedByUser() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val repository = AppRepository(ApiClient.create(server.url("/").toString(), MemorySession()), MemoryCache())
            repository.saveSelection(7, listOf(2, 2, 3))
            repository.saveSelection(8, listOf(9))
            assertEquals(listOf(2L, 3L), repository.selection(7))
            assertEquals(listOf(9L), repository.selection(8))
        } finally { server.shutdown() }
    }
    @Test fun orderSendsExplicitMockPaymentAndUsesServerTotals() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val repository = AppRepository(ApiClient.create(server.url("/").toString(), MemorySession()), MemoryCache())
            server.enqueue(MockResponse().setBody("""{"pedidoId":51,"usuarioId":7,"fecha":"2026-01-01","estado":"CONFIRMADO","subtotal":1200,"costoDespacho":3500,"total":4700,"direccion":"Calle ficticia 123","detalles":[]}"""))
            val order = repository.order(listOf(OrderLine(42, 2)), "Calle ficticia 123", true)
            assertEquals(51L, order.pedidoId)
            assertEquals(4700.0, order.total, 0.0)
            val request = server.takeRequest()
            assertEquals("/api/pedidos", request.path)
            assertTrue(request.body.readUtf8().contains("\"metodoPago\":\"SIMULADO\""))
            assertEquals(1, server.requestCount)
        } finally { server.shutdown() }
    }
    @Test fun unauthorizedClearsSessionAndDoesNotRetryPurchase() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val session = MemorySession().apply { save(Session("test-token", "Bearer", 7, "Ficticio", "persona@example.test", "CLIENTE")) }
            val repository = AppRepository(ApiClient.create(server.url("/").toString(), session), MemoryCache())
            server.enqueue(MockResponse().setResponseCode(401))
            try { repository.order(listOf(OrderLine(42, 1)), "Calle ficticia 123", true); fail("Expected HTTP error") }
            catch (e: retrofit2.HttpException) { assertEquals(401, e.code()) }
            assertNull(session.read())
            assertEquals(1, server.requestCount)
        } finally { server.shutdown() }
    }
    @Test fun rejectedPaymentIsExplicitAndDoesNotBecomeSuccess() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val repository = AppRepository(ApiClient.create(server.url("/").toString(), MemorySession()), MemoryCache())
            server.enqueue(MockResponse().setResponseCode(400).setBody("{\"error\":\"Pago rechazado\"}"))
            try { repository.order(listOf(OrderLine(42, 1)), "Calle ficticia 123", false); fail("Expected rejection") }
            catch (e: retrofit2.HttpException) { assertEquals(400, e.code()) }
            assertTrue(server.takeRequest().body.readUtf8().contains("\"pagoExitoso\":false"))
        } finally { server.shutdown() }
    }
    @Test fun catalogCacheRetainsServerDescriptionAndStock() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val repository = AppRepository(ApiClient.create(server.url("/").toString(), MemorySession()), MemoryCache())
            server.enqueue(MockResponse().setBody("""[{"id":42,"nombre":"Base sin alcohol ficticia","descripcion":"Demo","precio":1200,"stock":8,"disponible":true}]"""))
            val products = repository.refreshProducts()
            server.takeRequest()
            assertEquals("Demo", products.single().descripcion)
            assertEquals(8, repository.cachedProducts().single().stock)
            server.enqueue(MockResponse().setResponseCode(503))
            try { repository.refreshProducts(); fail("Expected error, not silent cached success") } catch (_: retrofit2.HttpException) {}
            assertEquals(42L, repository.cachedProducts().single().id)
        } finally { server.shutdown() }
    }
    @Test fun adminProductCrudUsesServerIdsAndMetricsHaveFourGroups() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val api = ApiClient.create(server.url("/").toString(), MemorySession())
            val product = ProductDto(42, "Base sin alcohol ficticia", "Demo", 1200.0, 8, true)
            server.enqueue(MockResponse().setBody("""{"id":42,"nombre":"Base sin alcohol ficticia","descripcion":"Demo","precio":1200,"stock":8,"disponible":true}"""))
            assertEquals(42L, api.updateProduct(42, product).id)
            assertEquals("PUT", server.takeRequest().method)
            server.enqueue(MockResponse().setResponseCode(204)); api.deleteProduct(42)
            assertEquals("/api/productos/42", server.takeRequest().path)
            server.enqueue(MockResponse().setBody("""{"ingredientesMasSeleccionados":[{"ingredienteId":3,"nombre":"Limón","selecciones":2}],"combinacionesFrecuentes":[{"ingredientes":"2,3","busquedas":1}],"recetasMasConsultadas":[{"recetaId":21,"nombre":"Demo","consultas":4}],"tendencias":[{"fecha":"2026-01-01","busquedas":1}]}"""))
            val metrics = api.metrics()
            assertEquals(2L, metrics.ingredientesMasSeleccionados.single().selecciones)
            assertEquals(1L, metrics.combinacionesFrecuentes.single().busquedas)
            assertEquals(4L, metrics.recetasMasConsultadas.single().consultas)
            assertEquals("2026-01-01", metrics.tendencias.single().fecha)
        } finally { server.shutdown() }
    }
    @Test fun sessionEncryptionRoundTripsWithoutPlaintext() {
        val key = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val encrypted = SessionCipher.encrypt("sensitive-test-session", key)
        assertFalse(encrypted.contains("sensitive"))
        assertEquals("sensitive-test-session", SessionCipher.decrypt(encrypted, key))
    }
    @Test fun recipeDetailReadsNestedIngredientAndRecordsViewSeparately() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val api = ApiClient.create(server.url("/").toString(), MemorySession())
            server.enqueue(MockResponse().setBody("""[{"id":1,"ingrediente":{"id":3,"nombre":"Limón","disponible":true,"clasificacion":"FRUTA","productoId":42},"cantidad":30,"unidadMedida":"ml"}]"""))
            val dose = api.recipeIngredients(21).single().dose()
            assertEquals(42L, dose.productoId)
            assertEquals("ml", dose.unidad)
            assertEquals("/api/recetas/21/ingredientes", server.takeRequest().path)
            server.enqueue(MockResponse().setResponseCode(204)); api.viewRecipe(21)
            assertEquals("/api/recetas/21/consulta", server.takeRequest().path)
            server.enqueue(MockResponse().setBody("""{"id":21,"nombre":"Demo sin alcohol","descripcion":"Ficticia","instrucciones":"Mezclar","tiempoPreparacion":5,"disponible":true}"""))
            assertEquals(21L, api.updateRecipe(21, RecipeDto(21, "Demo sin alcohol", "Ficticia", "Mezclar", 5, true)).id)
            assertEquals("PUT", server.takeRequest().method)
        } finally { server.shutdown() }
    }
    @Test fun storedSessionRequiresServerProfileValidationBeforeRestore() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val session = MemorySession().apply { save(Session("test-token", "Bearer", 7, "Old", "demo@example.test", "CLIENTE")) }
            val auth = AuthRepository(ApiClient.create(server.url("/").toString(), session), session)
            server.enqueue(MockResponse().setBody("""{"id":7,"nombre":"Validado","correo":"demo@example.test","rol":"CLIENTE"}"""))
            assertEquals("Validado", auth.restore()?.nombre)
            assertEquals("/api/perfil", server.takeRequest().path)
        } finally { server.shutdown() }
    }
    @Test fun adminIngredientCrudPreservesClassificationAndProductId() = runBlocking {
        val server = MockWebServer(); server.start()
        try {
            val api = ApiClient.create(server.url("/").toString(), MemorySession())
            val ingredient = IngredienteDto(3, "Base ficticia", true, "OUR_SOUR", 42)
            server.enqueue(MockResponse().setBody("""{"id":3,"nombre":"Base ficticia","disponible":true,"clasificacion":"OUR_SOUR","productoId":42}"""))
            assertEquals(42L, api.updateIngredient(3, ingredient).productoId)
            assertEquals("PUT", server.takeRequest().method)
            server.enqueue(MockResponse().setResponseCode(204)); api.deleteIngredient(3)
            assertEquals("/api/ingredientes/3", server.takeRequest().path)
        } finally { server.shutdown() }
    }
    @Test fun legacyLoginCannotGrantLocalAuthority() {
        val legacy = com.example.myapplication.viewmodel.LoginViewModel()
        legacy.cambiarMail("admin"); legacy.cambiarPass("123")
        assertFalse(legacy.validarLogin())
    }
    @Test fun everyHttpFailureHasVisibleSafeMessage() {
        for (code in listOf(400, 401, 403, 404, 409, 500)) {
            val error = retrofit2.HttpException(retrofit2.Response.error<Any>(code,
                "private-server-detail".toResponseBody()))
            val message = apiError(error)
            assertTrue(message.contains(code.toString()))
            assertFalse(message.contains("private-server-detail"))
        }
    }
    @Test fun staleUnauthorizedResponseCannotClearNewLoginSession() = runBlocking {
        val server = MockWebServer(); server.start()
        val entered = java.util.concurrent.CountDownLatch(1)
        val release = java.util.concurrent.CountDownLatch(1)
        try {
            val session = MemorySession().apply { save(Session("old-token", "Bearer", 7, "Demo", "old@example.test", "CLIENTE")) }
            val api = ApiClient.create(server.url("/").toString(), session)
            server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
                override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                    entered.countDown(); release.await()
                    return MockResponse().setResponseCode(401)
                }
            }
            val request = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { runCatching { api.ingredientes() } }
            assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS))
            session.save(Session("new-token", "Bearer", 8, "New", "new@example.test", "CLIENTE"))
            release.countDown(); request.await()
            assertEquals(8L, session.read()?.id)
        } finally { release.countDown(); server.shutdown() }
    }
}
