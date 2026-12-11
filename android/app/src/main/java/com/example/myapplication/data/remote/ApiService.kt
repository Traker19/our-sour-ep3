package com.example.myapplication.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

// No password/token is ever logged. All identity and role authority is server-side.
data class LoginRequest(val correo: String, val password: String)
data class RegistroRequest(val nombre: String, val correo: String, val password: String)
data class Session(val token: String, val tipo: String, val id: Long, val nombre: String, val correo: String, val rol: String)
interface SessionStore { fun read(): Session?; fun save(session: Session); fun clear() }
class MemorySession : SessionStore {
    @Volatile private var value: Session? = null
    override fun read() = value
    override fun save(session: Session) { value = session }
    override fun clear() { value = null }
}
interface ApiService {
    @POST("api/auth/login") suspend fun login(@Body request: LoginRequest): Session
    @POST("api/auth/registro") suspend fun registro(@Body request: RegistroRequest): Map<String, Any>
    @POST("api/recomendaciones") suspend fun recommend(@Body request: RecommendationRequest): List<RecommendationDto>
    @POST("api/pedidos") suspend fun order(@Body request: OrderRequest): OrderDto
    @GET("api/pedidos/mis-pedidos") suspend fun orders(): List<OrderDto>
    @GET("api/productos") suspend fun products(): List<ProductDto>
    @POST("api/productos") suspend fun createProduct(@Body product: ProductDto): ProductDto
    @PUT("api/productos/{id}") suspend fun updateProduct(@Path("id") id: Long, @Body product: ProductDto): ProductDto
    @DELETE("api/productos/{id}") suspend fun deleteProduct(@Path("id") id: Long)
    @GET("api/admin/metricas") suspend fun metrics(): MetricsDto
    @GET("api/recetas") suspend fun recipes(): List<RecipeDto>
    @GET("api/recetas/{id}") suspend fun recipe(@Path("id") id: Long): RecipeDto
    @GET("api/recetas/{id}/ingredientes") suspend fun recipeIngredients(@Path("id") id: Long): List<RecipeIngredientDto>
    @POST("api/recetas/{id}/consulta") suspend fun viewRecipe(@Path("id") id: Long)
    @POST("api/recetas") suspend fun createRecipe(@Body recipe: RecipeDto): RecipeDto
    @PUT("api/recetas/{id}") suspend fun updateRecipe(@Path("id") id: Long, @Body recipe: RecipeDto): RecipeDto
    @DELETE("api/recetas/{id}") suspend fun deleteRecipe(@Path("id") id: Long)
    @POST("api/recetas/{id}/ingredientes") suspend fun addRecipeIngredient(@Path("id") id: Long, @Body dose: AddDoseRequest): RecipeIngredientDto
    @GET("api/perfil") suspend fun profile(): ProfileDto
    @POST("api/ingredientes") suspend fun createIngredient(@Body ingredient: IngredienteDto): IngredienteDto
    @PUT("api/ingredientes/{id}") suspend fun updateIngredient(@Path("id") id: Long, @Body ingredient: IngredienteDto): IngredienteDto
    @DELETE("api/ingredientes/{id}") suspend fun deleteIngredient(@Path("id") id: Long)
    @GET("api/ingredientes") suspend fun ingredientes(): List<IngredienteDto>
}
data class ProfileDto(val id: Long, val nombre: String, val correo: String, val rol: String)
data class IngredienteDto(val id: Long, val nombre: String, val disponible: Boolean, val clasificacion: String, val productoId: Long?)
object ApiClient {
    fun create(url: String, session: SessionStore): ApiService {
        // Conexiones inactivas se descartan a los 5 s (el servidor cierra a los ~20 s): evita reutilizar una
        // conexión ya cerrada, sin activar reintentos automáticos (no se debe repetir una compra).
        val client = OkHttpClient.Builder()
            .connectionPool(okhttp3.ConnectionPool(5, 5, java.util.concurrent.TimeUnit.SECONDS))
            .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                if (!chain.request().url.encodedPath.startsWith("/api/auth/")) {
                    session.read()?.let { request.header("Authorization", "Bearer ${it.token}") }
                }
                val outgoing = request.build()
                chain.proceed(outgoing).also {
                    if (it.code == 401 && outgoing.header("Authorization") == session.read()?.let { current -> "Bearer ${current.token}" }) session.clear()
                }
            }.build()
        return Retrofit.Builder().baseUrl(url).client(client)
            .addConverterFactory(GsonConverterFactory.create()).build().create(ApiService::class.java)
    }
}
class AuthRepository(private val api: ApiService, private val session: SessionStore) {
    suspend fun login(correo: String, password: String): Session {
        session.clear()
        return api.login(LoginRequest(correo.trim().lowercase(), password)).also {
            require(it.token.isNotBlank() && it.id > 0 && it.rol in listOf("ADMIN", "CLIENTE")) { "Sesión inválida del servidor" }
            session.save(it)
        }
    }
    suspend fun restore(): Session? {
        val stored = session.read() ?: return null
        val profile = api.profile()
        require(profile.id == stored.id && profile.rol in listOf("ADMIN", "CLIENTE")) { "Sesión inválida" }
        return stored.copy(nombre = profile.nombre, correo = profile.correo, rol = profile.rol).also { session.save(it) }
    }
    suspend fun register(nombre: String, correo: String, password: String) {
        api.registro(RegistroRequest(nombre.trim(), correo.trim().lowercase(), password))
    }
}
