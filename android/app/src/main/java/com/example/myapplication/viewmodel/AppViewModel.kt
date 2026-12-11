package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.remote.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

class AppViewModel(val repository: AppRepository, private val sessionStore: SessionStore) : ViewModel() {
    private val pending = mutableListOf<kotlinx.coroutines.Job>()
    private fun cancelPending() { detailGeneration++; pending.toList().forEach { it.cancel() }; pending.clear(); recipeDetail.value = null }
    val ingredients = MutableStateFlow<List<IngredienteDto>>(emptyList())
    val products = MutableStateFlow<List<ProductDto>>(emptyList())
    val recipes = MutableStateFlow<List<RecipeDto>>(emptyList())
    val recommendations = MutableStateFlow<List<RecommendationDto>>(emptyList())
    val doses = MutableStateFlow<List<DoseDto>>(emptyList())
    val currentRecipe = MutableStateFlow<RecipeDto?>(null)
    val metrics = MutableStateFlow<MetricsDto?>(null)
    val orders = MutableStateFlow<List<OrderDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val cached = MutableStateFlow(false)
    fun action(block: suspend () -> Unit) = viewModelScope.launch {
        try { block() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { report(e) }
    }.also { job -> pending += job; job.invokeOnCompletion { pending.remove(job) } }
    fun loggedIn() {
        cancelPending()
        expired.value = false
        error.value = ""
        lastOrder.value = null
        recommendations.value = emptyList()
        val user = sessionStore.read() ?: return
        selected.value = emptyList()
        action {
            val saved = repository.selection(user.id)
            if (sessionStore.read()?.id != user.id) return@action
            selected.value = saved
            refresh()
        }
    }
    fun refresh() = action {
        loading.value = true
        try {
            products.value = repository.cachedProducts()
            recipes.value = repository.cachedRecipes()
            ingredients.value = repository.cachedIngredients()
            cached.value = products.value.isNotEmpty() || ingredients.value.isNotEmpty()
            products.value = repository.refreshProducts()
            refreshSelectionCatalog()
            recipes.value = repository.refreshRecipes()
            cached.value = false
        } finally { loading.value = false }
    }
    private suspend fun refreshSelectionCatalog() {
        val userId = sessionStore.read()?.id
        val catalog = repository.refreshIngredients()
        if (sessionStore.read()?.id != userId) return
        ingredients.value = catalog
        val available = catalog.filter { it.disponible }.map { it.id }.toSet()
        val adjusted = selected.value.filter { it in available }
        if (adjusted != selected.value) {
            selected.value = adjusted
            if (userId != null) repository.saveSelection(userId, adjusted)
            error.value = "Se ajustó tu selección: se quitaron ingredientes eliminados o no disponibles."
        }
    }
    fun search(completed: () -> Unit) = action {
        loading.value = true
        recommendations.value = emptyList()
        try {
            refreshSelectionCatalog()
            recommendations.value = repository.recommend(selected.value)
            completed()
        } finally { loading.value = false }
    }
    data class RecipeDetail(val recipe: RecipeDto, val doses: List<DoseDto>)
    val recipeDetail = MutableStateFlow<RecipeDetail?>(null)
    private var detailGeneration = 0L
    private var detailJob: kotlinx.coroutines.Job? = null
    fun detail(id: Long): kotlinx.coroutines.Job {
        val generation = ++detailGeneration
        detailJob?.cancel()
        recipeDetail.value = null
        currentRecipe.value = null
        doses.value = emptyList()
        return action {
            val recipe = repository.api.recipe(id)
            val recipeDoses = repository.api.recipeIngredients(id).map { it.dose() }
            if (generation != detailGeneration) return@action
            recipeDetail.value = RecipeDetail(recipe, recipeDoses)
            currentRecipe.value = recipe
            doses.value = recipeDoses
            repository.api.viewRecipe(id)
        }.also { detailJob = it }
    }
    fun loadOrders() = action {
        orders.value = repository.api.orders()
        purchaseUncertain.value = false
    }
    fun loadMetrics() = action { metrics.value = repository.api.metrics() }
    fun logout() {
        cancelPending()
        sessionStore.clear()
        selected.value = emptyList()
        recommendations.value = emptyList()
        currentRecipe.value = null
        doses.value = emptyList()
        orders.value = emptyList()
        metrics.value = null
        lastOrder.value = null
    }
    val selected = MutableStateFlow<List<Long>>(emptyList())
    fun select(ids: List<Long>) {
        val user = sessionStore.read() ?: return
        val snapshot = ids.distinct().sorted()
        selected.value = snapshot
        action { repository.saveSelection(user.id, snapshot) }
    }
    val paying = MutableStateFlow(false)
    val lastOrder = MutableStateFlow<OrderDto?>(null)
    val error = MutableStateFlow("")
    val expired = MutableStateFlow(false)
    val purchaseUncertain = MutableStateFlow(false)
    fun report(e: Throwable) {
        error.value = apiError(e)
        if (e is retrofit2.HttpException && e.code() == 401) expired.value = true
    }
    fun pay(lines: List<OrderLine>, address: String, success: Boolean, completed: (OrderDto) -> Unit) {
        if (paying.value || purchaseUncertain.value) return
        paying.value = true
        viewModelScope.launch {
            try {
                val order = repository.order(lines, address, success)
                lastOrder.value = order
                completed(order)
            } catch (e: Exception) {
                if (e is IOException) purchaseUncertain.value = true
                report(e)
            } finally { paying.value = false }
        }.also { job -> pending += job; job.invokeOnCompletion { pending.remove(job) } }
    }
}
