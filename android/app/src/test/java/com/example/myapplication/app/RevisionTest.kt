package com.example.myapplication.app

import com.example.myapplication.data.remote.*
import com.example.myapplication.viewmodel.AppViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RevisionTest {
    private val unused = java.lang.reflect.Proxy.newProxyInstance(ApiService::class.java.classLoader, arrayOf(ApiService::class.java)) { _, method, _ -> error("Unexpected API call ${method.name}") } as ApiService
    private fun recipe(id: Long) = RecipeDto(id, "Mocktail ficticio $id", "Sin alcohol", "Mezclar", 1, true)
    private fun dose(id: Long) = RecipeIngredientDto(id, IngredienteDto(id, "Fruta ficticia $id", true, "FRUTA", null), id.toDouble(), "ml")

    @Test fun refreshedCatalogRemovesUnavailableAndDeletedFrequentIdsOnlyForCurrentUser() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val session = MemorySession().apply { save(Session("fake", "Bearer", 7, "Demo", "demo@example.test", "CLIENTE")) }
            val api = object : ApiService by unused {
                override suspend fun products() = emptyList<ProductDto>()
                override suspend fun recipes() = emptyList<RecipeDto>()
                override suspend fun ingredientes() = listOf(IngredienteDto(1, "Fruta ficticia", true, "FRUTA", null), IngredienteDto(2, "Base ficticia", false, "OUR_SOUR", null))
            }
            val repo = AppRepository(api, MemoryCache())
            repo.saveSelection(7, listOf(1, 2, 3)); repo.saveSelection(8, listOf(2, 3))
            val vm = AppViewModel(repo, session)
            vm.loggedIn(); advanceUntilIdle()
            assertEquals(listOf(1L), vm.selected.value)
            assertEquals(listOf(1L), repo.selection(7))
            assertEquals(listOf(2L, 3L), repo.selection(8))
            assertTrue(vm.error.value.contains("selección", ignoreCase = true))
        } finally { Dispatchers.resetMain() }
    }

    @Test fun slowDetailCannotOverwriteNewerRecipeOrDoses() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val releaseA = CompletableDeferred<Unit>()
            val api = object : ApiService by unused {
                override suspend fun recipe(id: Long): RecipeDto {
                    if (id == 1L) withContext(NonCancellable) { releaseA.await() }
                    return this@RevisionTest.recipe(id)
                }
                override suspend fun recipeIngredients(id: Long) = listOf(dose(id))
                override suspend fun viewRecipe(id: Long) {}
            }
            val vm = AppViewModel(AppRepository(api, MemoryCache()), MemorySession())
            vm.detail(1); runCurrent()
            vm.detail(2); runCurrent()
            assertEquals(2L, vm.currentRecipe.value?.id)
            releaseA.complete(Unit); advanceUntilIdle()
            assertEquals(2L, vm.currentRecipe.value?.id)
            assertEquals(2L, vm.doses.value.single().ingredienteId)
        } finally { Dispatchers.resetMain() }
    }
}
