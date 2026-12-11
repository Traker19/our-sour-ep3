package com.example.myapplication.app

import com.example.myapplication.data.remote.*
import com.example.myapplication.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import okhttp3.mockwebserver.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    @Test fun doublePaymentClickCreatesOnlyOneServerOrder() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val server = MockWebServer(); server.start()
        try {
            val session = MemorySession()
            val vm = AppViewModel(AppRepository(ApiClient.create(server.url("/").toString(), session), MemoryCache()), session)
            server.enqueue(MockResponse().setBody("""{"pedidoId":51,"total":4700,"direccion":"Ficticia 123","detalles":[]}"""))
            val completed = kotlinx.coroutines.CompletableDeferred<OrderDto>()
            vm.pay(listOf(OrderLine(42, 1)), "Ficticia 123", true) { completed.complete(it) }
            vm.pay(listOf(OrderLine(42, 1)), "Ficticia 123", true) {}
            completed.await()
            advanceUntilIdle()
            assertEquals(1, server.requestCount)
            assertEquals(51L, vm.lastOrder.value?.pedidoId)
            assertFalse(vm.paying.value)
        } finally { server.shutdown(); Dispatchers.resetMain() }
    }
    @Test fun paymentCancelledByLogoutDoesNotLeakIntoUi() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val releaseOrder = kotlinx.coroutines.CompletableDeferred<OrderDto>()
        try {
            val session = MemorySession().apply { save(Session("fake", "Bearer", 7, "Demo", "demo@example.test", "CLIENTE")) }
            var orderCalls = 0
            var callbackCalls = 0
            var orderCancelled = false
            val unusedApi = java.lang.reflect.Proxy.newProxyInstance(
                ApiService::class.java.classLoader, arrayOf(ApiService::class.java)
            ) { _, method, _ -> error("Unexpected API call ${method.name}") } as ApiService
            val api = object : ApiService by unusedApi {
                override suspend fun order(request: OrderRequest): OrderDto {
                    orderCalls++
                    assertEquals("SIMULADO", request.metodoPago)
                    try {
                        return releaseOrder.await()
                    } finally { orderCancelled = !kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]!!.isActive }
                }
            }
            val vm = AppViewModel(AppRepository(api, MemoryCache()), session)
            // Fictitious SIN ALCOHOL item; no server or real payment is involved.
            vm.pay(listOf(OrderLine(42, 1)), "Ficticia 123", true) { callbackCalls++ }
            runCurrent()
            assertEquals("Order must be suspended before logout", 1, orderCalls)
            assertTrue(vm.paying.value)

            vm.logout()
            advanceUntilIdle()

            assertTrue("Logout must cancel the pending order", orderCancelled)
            assertNull(session.read())
            assertFalse("Cancellation must still reset paying in finally", vm.paying.value)
            assertNull(vm.lastOrder.value)
            assertEquals(0, callbackCalls)
            assertEquals("Cancellation must not retry the order", 1, orderCalls)
            assertEquals("Cancelled payment must not reach the logged-out UI", "", vm.error.value)
        } finally { releaseOrder.cancel(); Dispatchers.resetMain() }
    }

    @Test fun selectionFailureFromLoggedOutSessionDoesNotLeakIntoUi() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val releaseWrite = kotlinx.coroutines.CompletableDeferred<Unit>()
        try {
            val session = MemorySession().apply { save(Session("fake", "Bearer", 7, "Demo", "demo@example.test", "CLIENTE")) }
            var writeStarted = false
            val cache = object : CacheStore {
                override suspend fun get(key: String): String? = null
                override suspend fun put(key: String, json: String) {
                    writeStarted = true
                    releaseWrite.await()
                    throw java.io.IOException("Fictitious cache failure")
                }
            }
            val unusedApi = java.lang.reflect.Proxy.newProxyInstance(
                ApiService::class.java.classLoader, arrayOf(ApiService::class.java)
            ) { _, method, _ -> error("Unexpected API call ${method.name}") } as ApiService
            val vm = AppViewModel(AppRepository(unusedApi, cache), session)
            vm.select(listOf(2))
            runCurrent()
            assertTrue("Selection write must be pending before logout", writeStarted)

            vm.logout()
            releaseWrite.complete(Unit)
            advanceUntilIdle()

            assertNull(session.read())
            assertTrue(vm.selected.value.isEmpty())
            assertEquals("Old session failure must not reach the logged-out UI", "", vm.error.value)
        } finally { releaseWrite.complete(Unit); Dispatchers.resetMain() }
    }

    @Test fun selectionPersistsForLoggedInUserAndRemoteErrorsAreVisible() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val server = MockWebServer(); server.start()
        try {
            val session = MemorySession().apply { save(Session("test-token", "Bearer", 7, "Demo", "demo@example.test", "CLIENTE")) }
            val repository = AppRepository(ApiClient.create(server.url("/").toString(), session), MemoryCache())
            val vm = AppViewModel(repository, session)
            vm.select(listOf(3, 2, 3))
            advanceUntilIdle()
            assertEquals(listOf(2L, 3L), repository.selection(7))
            assertEquals(listOf(2L, 3L), vm.selected.value)
            vm.report(java.io.IOException("not shown verbatim"))
            assertTrue(vm.error.value.contains("Sin conexión"))
        } finally { server.shutdown(); Dispatchers.resetMain() }
    }
}
