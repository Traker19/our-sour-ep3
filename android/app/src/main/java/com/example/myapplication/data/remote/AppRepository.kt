package com.example.myapplication.data.remote

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class RecommendationRequest(val ingredientes: List<Long>)
data class DoseDto(val ingredienteId: Long, val nombre: String, val cantidad: Double, val unidad: String, val productoId: Long?) {
    fun label() = "#$ingredienteId $nombre: $cantidad $unidad" + (productoId?.let { " · producto #$it" } ?: "")
}
data class RecommendationDto(val recetaId: Long, val nombreReceta: String,
    val porcentajeCoincidencia: Double, val faltantes: List<String>,
    val faltantesDetalle: List<DoseDto>, val dosificacion: List<DoseDto>) {
    fun missingProductIds() = faltantesDetalle.mapNotNull { it.productoId }.distinct()
}
interface CacheStore {
    suspend fun get(key: String): String?
    suspend fun put(key: String, json: String)
}
class MemoryCache : CacheStore {
    private val values = mutableMapOf<String, String>()
    override suspend fun get(key: String) = values[key]
    override suspend fun put(key: String, json: String) { values[key] = json }
}
class AppRepository(val api: ApiService, private val cache: CacheStore) {
    private val gson = Gson()
    suspend fun refreshIngredients(): List<IngredienteDto> = api.ingredientes().also { cache.put("ingredients", gson.toJson(it)) }
    suspend fun cachedIngredients(): List<IngredienteDto> = cache.get("ingredients")?.let {
        gson.fromJson(it, object : TypeToken<List<IngredienteDto>>() {}.type)
    } ?: emptyList()
    suspend fun refreshRecipes(): List<RecipeDto> = api.recipes().also { cache.put("recipes", gson.toJson(it)) }
    suspend fun cachedRecipes(): List<RecipeDto> = cache.get("recipes")?.let {
        gson.fromJson(it, object : TypeToken<List<RecipeDto>>() {}.type)
    } ?: emptyList()
    suspend fun refreshProducts(): List<ProductDto> = api.products().also { cache.put("products", gson.toJson(it)) }
    suspend fun cachedProducts(): List<ProductDto> = cache.get("products")?.let {
        gson.fromJson(it, object : TypeToken<List<ProductDto>>() {}.type)
    } ?: emptyList()
    suspend fun order(lines: List<OrderLine>, address: String, success: Boolean): OrderDto {
        require(lines.isNotEmpty() && lines.all { it.productoId > 0 && it.cantidad in 1..999 }) { "Carrito inválido" }
        require(address.isNotBlank()) { "Ingresa una dirección ficticia" }
        return api.order(OrderRequest(lines, address.trim(), "SIMULADO", success))
    }
    suspend fun recommend(ids: List<Long>): List<RecommendationDto> {
        require(ids.isNotEmpty() && ids.all { it > 0 }) { "Selecciona ingredientes válidos" }
        return api.recommend(RecommendationRequest(ids.distinct().sorted()))
    }
    suspend fun saveSelection(userId: Long, ids: List<Long>) {
        require(userId > 0 && ids.all { it > 0 })
        cache.put("selection:$userId", gson.toJson(ids.distinct().sorted()))
    }
    suspend fun selection(userId: Long): List<Long> = cache.get("selection:$userId")?.let {
        gson.fromJson(it, object : TypeToken<List<Long>>() {}.type)
    } ?: emptyList()
}
