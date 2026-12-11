
package com.example.myapplication

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.myapplication.data.remote.*
import com.example.myapplication.viewmodel.AppViewModel
import com.example.myapplication.view.MyOrdersScreen
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.room.Room

import com.example.myapplication.data.local.OurSourDatabase
import com.example.myapplication.data.local.RecetaEntity
import com.example.myapplication.data.local.ConsultaRecetaEntity
import com.example.myapplication.navigation.Routes
import com.example.myapplication.ui.theme.MyApplicationTheme

import com.example.myapplication.view.AdminHomeScreen
import com.example.myapplication.view.AdminProductsScreen
import com.example.myapplication.view.AdminRecipesScreen
import com.example.myapplication.view.RecetaAdmin
import com.example.myapplication.view.CartScreen
import com.example.myapplication.view.HomeScreen
import com.example.myapplication.view.IngredientsScreen
import com.example.myapplication.view.ItemCarrito
import com.example.myapplication.view.RegistroScreen
import com.example.myapplication.view.LoginScreen
import com.example.myapplication.view.OrderConfirmationScreen
import com.example.myapplication.view.PaymentScreen
import com.example.myapplication.view.ProductsScreen
import com.example.myapplication.view.QrScannerScreen
import com.example.myapplication.view.RecipeDetailScreen
import com.example.myapplication.view.RecipesScreen
import com.example.myapplication.view.ShippingScreen

import com.example.myapplication.viewmodel.IngredientesViewModel
import com.example.myapplication.viewmodel.IngredientesViewModelFactory
import com.example.myapplication.viewmodel.ProductosViewModel
import com.example.myapplication.viewmodel.ProductosViewModelFactory
import com.example.myapplication.viewmodel.RecetasViewModel
import com.example.myapplication.viewmodel.RecetasViewModelFactory

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.myapplication.view.AdminStatisticsScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // BASE DE DATOS ROOM
        val database = Room.databaseBuilder(
            applicationContext,
            OurSourDatabase::class.java,
            "oursour_database"
        )
            .addMigrations(
                OurSourDatabase.MIGRATION_1_2,
                OurSourDatabase.MIGRATION_2_3,
                OurSourDatabase.MIGRATION_3_4,
                OurSourDatabase.MIGRATION_4_5,
                OurSourDatabase.MIGRATION_5_6
            )
            .build()

        val sessionStore = com.example.myapplication.data.remote.KeystoreSession(applicationContext)
        val api = com.example.myapplication.data.remote.ApiClient.create(BuildConfig.API_BASE_URL, sessionStore)
        val authRepository = com.example.myapplication.data.remote.AuthRepository(api, sessionStore)
        val repository = AppRepository(api, com.example.myapplication.data.local.RoomCache(database.apiCacheDao()))
        val appViewModel = androidx.lifecycle.ViewModelProvider(this, object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST") override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T = AppViewModel(repository, sessionStore) as T
        })[AppViewModel::class.java]
        val productosFactory = ProductosViewModelFactory(appViewModel)
        val recetasFactory = RecetasViewModelFactory(appViewModel)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {

                val navController = rememberNavController()
                val scope = rememberCoroutineScope()

                var rolUsuario by remember {
                    mutableStateOf("")
                }

                val carrito = remember {
                    mutableStateListOf<ItemCarrito>()
                }

                val ingredientesParaRecetas by appViewModel.selected.collectAsState()
                val ingredientesRemotos by appViewModel.ingredients.collectAsState()
                val recomendaciones by appViewModel.recommendations.collectAsState()
                val detalleReceta by appViewModel.recipeDetail.collectAsState()
                val dosificacion by appViewModel.doses.collectAsState()
                val metricas by appViewModel.metrics.collectAsState()
                val pedidos by appViewModel.orders.collectAsState()
                val errorRemoto by appViewModel.error.collectAsState()
                val cargando by appViewModel.loading.collectAsState()
                val cacheActiva by appViewModel.cached.collectAsState()
                val sesionVencida by appViewModel.expired.collectAsState()
                val pagando by appViewModel.paying.collectAsState()
                val incierto by appViewModel.purchaseUncertain.collectAsState()

                var direccionPedido by remember {
                    mutableStateOf("")
                }

                var costoDespacho by remember {
                    mutableIntStateOf(0)
                }

                var numeroPedido by remember {
                    mutableStateOf("")
                }

                var totalConfirmado by remember {
                    mutableIntStateOf(0)
                }

                var procesandoPago by remember {
                    mutableStateOf(false)
                }

                val subtotal = carrito.sumOf {
                    it.precio * it.cantidad
                }

                // VIEWMODELS
                val productosViewModel: ProductosViewModel =
                    viewModel(factory = productosFactory)

                val recetasViewModel: RecetasViewModel =
                    viewModel(factory = recetasFactory)

                // DATOS DE ROOM
                val productosRoom by productosViewModel.productos
                    .collectAsState(initial = emptyList())

                val recetasRoom by recetasViewModel.recetas
                    .collectAsState(initial = emptyList())

                val estadisticasRecetas = metricas?.recetasMasConsultadas.orEmpty().map {
                    com.example.myapplication.data.local.EstadisticaReceta(it.recetaId.toInt(), it.nombre, it.consultas.toInt())
                }
                val totalConsultas = metricas?.recetasMasConsultadas.orEmpty().sumOf { it.consultas }.toInt()

                // AGREGAR PRODUCTOS AL CARRITO
                val agregarProductoAlCarrito:
                            (Int, String, Int) -> Unit =
                    { productoId, nombre, precio ->

                        val productoServidor = appViewModel.products.value.firstOrNull { it.id == productoId.toLong() }
                        val cantidadActual = carrito.firstOrNull { it.productoId == productoId }?.cantidad ?: 0
                        if (productoServidor?.disponible == true && cantidadActual < productoServidor.stock && cantidadActual < 999) {
                            val indice = carrito.indexOfFirst {
                                it.productoId == productoId
                            }

                            if (indice >= 0) {
                                val actual = carrito[indice]

                                carrito[indice] = actual.copy(
                                    cantidad = actual.cantidad + 1
                                )
                            } else {
                                carrito.add(
                                    ItemCarrito(
                                        nombre = nombre,
                                        precio = precio,
                                        cantidad = 1,
                                        productoId = productoId
                                    )
                                )
                            }
                        }
                    }

                // CERRAR SESIÓN
                val cerrarSesion: () -> Unit = {
                    rolUsuario = ""
                    carrito.clear()
                    appViewModel.logout()
                    direccionPedido = ""
                    costoDespacho = 0
                    numeroPedido = ""
                    totalConfirmado = 0
                    procesandoPago = false

                    navController.navigate(Routes.LOGIN) {
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }

                LaunchedEffect(sesionVencida) { if (sesionVencida) cerrarSesion() }
                val backEntry by navController.currentBackStackEntryAsState()
                LaunchedEffect(backEntry?.destination?.route, rolUsuario) {
                    val route = backEntry?.destination?.route.orEmpty()
                    if (route.isNotEmpty() && route !in listOf(Routes.LOGIN, Routes.REGISTRO) &&
                        (rolUsuario.isEmpty() || (route.startsWith("admin_") && rolUsuario != "ADMIN"))) cerrarSesion()
                }
                Column(Modifier.fillMaxSize().background(Color(0xFF101010)).safeDrawingPadding()) {
                if (rolUsuario.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (cacheActiva) "Caché local · datos no confirmados" else "", color = Color(0xFFF2C14E))
                        TextButton(onClick = { appViewModel.refresh() }) { Text("Actualizar") }
                    }
                }
                if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (errorRemoto.isNotEmpty()) {
                    Text(errorRemoto, color = Color(0xFFFF7777), modifier = Modifier.padding(12.dp))
                    TextButton(onClick = { appViewModel.error.value = "" }) { Text("Cerrar aviso") }
                }
                NavHost(
                    modifier = Modifier.weight(1f),
                    navController = navController,
                    startDestination = Routes.LOGIN
                ) {

                    // LOGIN
                    composable(Routes.LOGIN) {
                        LoginScreen(
                            auth = authRepository,
                            onRegistroClick = { navController.navigate(Routes.REGISTRO) },
                            onLoginSuccess = { rol ->
                                rolUsuario = rol
                                appViewModel.loggedIn()

                                val destino =
                                    if (rol == "ADMIN") {
                                        "admin_home"
                                    } else {
                                        Routes.HOME
                                    }

                                navController.navigate(destino) {
                                    popUpTo(Routes.LOGIN) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    // REGISTRO REMOTO
                    composable(Routes.REGISTRO) {
                        RegistroScreen(
                            auth = authRepository,
                            onVolver = { navController.popBackStack() },
                            onRegistroExitoso = {
                                navController.popBackStack()
                                Toast.makeText(this@MainActivity, "Cuenta creada. Inicia sesion.", Toast.LENGTH_LONG).show()
                            }
                        )
                    }

                    // HOME CLIENTE
                    composable(Routes.HOME) {
                        if (rolUsuario != "CLIENTE") {
                            LaunchedEffect(rolUsuario) {
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo(Routes.HOME) {
                                        inclusive = true
                                    }
                                }
                            }
                        } else {
                            HomeScreen(
                                onExplorarClick = {
                                    navController.navigate(Routes.INGREDIENTS)
                                },
                                onQrClick = {
                                    navController.navigate(Routes.QR_SCANNER)
                                },
                                onRecetasClick = {
                                    navController.navigate(Routes.INGREDIENTS)
                                },
                                onProductosClick = {
                                    navController.navigate(Routes.PRODUCTS)
                                },
                                onCarritoClick = {
                                    navController.navigate(Routes.CART)
                                },
                                onMisPedidosClick = { navController.navigate("my_orders") },
                                onCerrarSesionClick = cerrarSesion
                            )
                        }
                    }

                    // PANEL ADMINISTRADOR
                    composable("admin_home") {
                        if (rolUsuario != "ADMIN") {
                            LaunchedEffect(rolUsuario) {
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo("admin_home") {
                                        inclusive = true
                                    }
                                }
                            }
                        } else {
                            AdminHomeScreen(
                                onIngredientesClick = { navController.navigate("admin_ingredients") },
                                onGestionarProductosClick = {
                                    navController.navigate("admin_products")
                                },
                                onGestionarRecetasClick = {
                                    navController.navigate("admin_recipes")
                                },
                                onEstadisticasClick = {
                                    navController.navigate("admin_statistics")
                                },
                                onCerrarSesionClick = cerrarSesion
                            )
                        }
                    }

                    // GESTIÓN DE PRODUCTOS
                    composable("admin_products") {
                        if (rolUsuario != "ADMIN") {
                            LaunchedEffect(rolUsuario) {
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo("admin_products") {
                                        inclusive = true
                                    }
                                }
                            }
                        } else {
                            AdminProductsScreen(
                                productosViewModel = productosViewModel,
                                onVolverClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    // GESTIÓN DE RECETAS
                    composable("admin_recipes") {
                        if (rolUsuario != "ADMIN") {
                            LaunchedEffect(rolUsuario) {
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo("admin_recipes") {
                                        inclusive = true
                                    }
                                }
                            }
                        } else {
                            AdminRecipesScreen(
                                recetas = recetasRoom.map { receta ->
                                    RecetaAdmin(
                                        id = receta.id,
                                        nombre = receta.nombre,
                                        ingredientes = receta.ingredientes,
                                        preparacion = receta.preparacion
                                    )
                                },
                                onDosificacion = { navController.navigate("admin_doses/$it") },
                                onGuardarReceta = { receta ->
                                    val existente = recetasRoom.find {
                                        it.id == receta.id
                                    }

                                    recetasViewModel.guardarReceta(
                                        RecetaEntity(
                                            id = if (existente != null) {
                                                receta.id
                                            } else {
                                                0
                                            },
                                            nombre = receta.nombre,
                                            ingredientes = receta.ingredientes,
                                            preparacion = receta.preparacion
                                        )
                                    )
                                },
                                onEliminarReceta = { id ->
                                    val receta = recetasRoom.find {
                                        it.id == id
                                    }

                                    if (receta != null) {
                                        recetasViewModel.eliminarReceta(receta)
                                    }
                                },
                                onVolverClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    composable("admin_ingredients") {
                        com.example.myapplication.view.AdminIngredientsScreen(ingredientesRemotos,
                            save = { item -> appViewModel.action {
                                if (item.id == 0L) api.createIngredient(item) else api.updateIngredient(item.id, item)
                                appViewModel.ingredients.value = repository.refreshIngredients()
                            } },
                            delete = { id -> appViewModel.action {
                                api.deleteIngredient(id)
                                appViewModel.ingredients.value = repository.refreshIngredients()
                            } }, back = { navController.popBackStack() })
                    }
                    composable("admin_doses/{id}") { entry ->
                        val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0
                        LaunchedEffect(id) { appViewModel.action { appViewModel.doses.value = api.recipeIngredients(id).map { it.dose() } } }
                        com.example.myapplication.view.AdminRecipeDosesScreen(id, dosificacion, ingredientesRemotos,
                            add = { dose -> appViewModel.action {
                                api.addRecipeIngredient(id, dose)
                                appViewModel.doses.value = api.recipeIngredients(id).map { it.dose() }
                            } }, back = { navController.popBackStack() })
                    }
                    // ESTADÍSTICAS ADMINISTRADOR
                    composable("admin_statistics") {
                        LaunchedEffect(Unit) { appViewModel.loadMetrics() }
                        if (rolUsuario != "ADMIN") {
                            LaunchedEffect(rolUsuario) {
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo("admin_statistics") {
                                        inclusive = true
                                    }
                                }
                            }
                        } else {
                            AdminStatisticsScreen(
                                metricas = metricas,
                                totalRecetas = recetasRoom.size,
                                totalProductos = productosRoom.size,
                                productosStockBajo = productosRoom.count {
                                    it.stock < 5
                                },
                                totalConsultas = totalConsultas,
                                estadisticasRecetas = estadisticasRecetas,
                                onVolverClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    // INGREDIENTES REMOTOS + FRECUENTES ROOM POR USUARIO
                    composable(Routes.INGREDIENTS) {
                        IngredientsScreen(
                            ingredientes = ingredientesRemotos,
                            ingredientesSeleccionados = ingredientesParaRecetas,
                            onSeleccionCambio = { appViewModel.select(it) },
                            onBuscarRecetasClick = { appViewModel.search { navController.navigate(Routes.RECIPES) } },
                            onVolverClick = { navController.popBackStack() }
                        )
                    }

                    // ESCÁNER QR
                    composable(Routes.QR_SCANNER) {
                        QrScannerScreen(
                            onVolverClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    // RECETAS CLIENTE
                    composable(Routes.RECIPES) {
                        RecipesScreen(
                            recomendaciones = recomendaciones,
                            onVerDetalleClick = { nombreReceta ->
                                navController.navigate(
                                    "${Routes.RECIPE_DETAIL}/${Uri.encode(nombreReceta)}"
                                )
                            },
                            onVolverClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    // DETALLE DE RECETA
                    composable(
                        route = "${Routes.RECIPE_DETAIL}/{nombreReceta}",
                        arguments = listOf(
                            navArgument("nombreReceta") {
                                type = NavType.StringType
                            }
                        )
                    ) { entry ->

                        val nombreReceta =
                            entry.arguments?.getString("nombreReceta")
                                .orEmpty()

                        val recetaId = nombreReceta.toLongOrNull()
                        LaunchedEffect(recetaId) { recetaId?.let { appViewModel.detail(it) } }
                        val detalleActual = detalleReceta?.takeIf { it.recipe.id == recetaId }
                        val recetaRemota = detalleActual?.recipe
                        val dosisActuales = detalleActual?.doses.orEmpty()
                        val recetaActual = recetaRemota?.let {
                            RecetaEntity(it.id!!.toInt(), it.nombre, "", it.instrucciones)
                        }
                        val faltantesActuales = dosisActuales.filter { it.ingredienteId !in ingredientesParaRecetas }

                        RecipeDetailScreen(
                            nombreReceta = recetaRemota?.nombre ?: "Cargando receta #$nombreReceta",
                            dosificacion = dosisActuales,
                            faltantes = faltantesActuales,
                            receta = recetaActual,
                            onProductosClick = {
                                navController.navigate(Routes.PRODUCTS)
                            },
                            onAgregarCarritoClick = { productosIds ->
                                var agregados = 0
                                productosIds.forEach { id ->
                                    val producto = productosRoom.firstOrNull { it.id.toLong() == id }
                                    if (producto != null && producto.stock > 0) {
                                        agregarProductoAlCarrito(producto.id, producto.nombre, producto.precio)
                                        agregados++
                                    }
                                }
                                if (agregados > 0) navController.navigate(Routes.CART)
                                else Toast.makeText(applicationContext, "Los faltantes no tienen productos disponibles", Toast.LENGTH_LONG).show()
                            },
                            onVolverClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    // CATÁLOGO
                    composable(Routes.PRODUCTS) {
                        ProductsScreen(
                            productosViewModel = productosViewModel,
                            onAgregarCarrito = { id, _ ->
                                val producto = productosRoom.find { it.id == id }

                                if (
                                    producto != null &&
                                    producto.stock > 0
                                ) {
                                    agregarProductoAlCarrito(
                                        producto.id,
                                        producto.nombre,
                                        producto.precio
                                    )
                                } else {
                                    Toast.makeText(
                                        applicationContext,
                                        "Producto sin stock o no disponible",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onVerCarritoClick = {
                                navController.navigate(Routes.CART)
                            },
                            onVolverClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    // CARRITO
                    composable(Routes.CART) {
                        CartScreen(
                            productos = carrito,
                            onEliminarProducto = { id ->
                                carrito.removeAll {
                                    it.productoId == id
                                }
                            },
                            onCantidadCambio = { id, cantidad ->
                                val indice = carrito.indexOfFirst { it.productoId == id }
                                val stock = appViewModel.products.value.firstOrNull { it.id == id.toLong() }?.stock ?: 0
                                if (indice >= 0) {
                                    if (cantidad <= 0) carrito.removeAt(indice)
                                    else if (cantidad <= stock && cantidad <= 999) carrito[indice] = carrito[indice].copy(cantidad = cantidad)
                                }
                            },
                            onContinuarPedido = {
                                if (carrito.isNotEmpty()) {
                                    navController.navigate(Routes.SHIPPING)
                                }
                            },
                            onVolverClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    // DESPACHO
                    composable(Routes.SHIPPING) {
                        ShippingScreen(
                            subtotal = subtotal,
                            onContinuarClick = { direccion, despacho ->
                                direccionPedido = direccion
                                costoDespacho = despacho
                                navController.navigate(Routes.PAYMENT)
                            },
                            onVolverClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    // PAGO
                    composable(Routes.PAYMENT) {
                        PaymentScreen(
                            subtotal = subtotal,
                            costoDespacho = costoDespacho,
                            direccion = direccionPedido,
                            procesando = pagando,
                            incierto = incierto,
                            onMisPedidos = { navController.navigate("my_orders") },
                            onPagoRechazado = {
                                appViewModel.pay(carrito.map { OrderLine(it.productoId.toLong(), it.cantidad) }, direccionPedido, false) {}
                            },
                            onPagoExitoso = {
                                appViewModel.pay(carrito.map { OrderLine(it.productoId.toLong(), it.cantidad) }, direccionPedido, true) { pedido ->
                                    totalConfirmado = pedido.total.toInt()
                                    costoDespacho = pedido.costoDespacho.toInt()
                                    numeroPedido = pedido.pedidoId.toString()
                                    direccionPedido = pedido.direccion
                                    carrito.clear()
                                    navController.navigate(Routes.ORDER_CONFIRMATION) {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                    appViewModel.refresh()
                                }
                            },
                            onVolverClick = {
                                if (!pagando) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable("my_orders") {
                        LaunchedEffect(Unit) { appViewModel.loadOrders() }
                        MyOrdersScreen(pedidos, { appViewModel.loadOrders() }, { navController.popBackStack() })
                    }
                    // CONFIRMACIÓN
                    composable(Routes.ORDER_CONFIRMATION) {
                        OrderConfirmationScreen(
                            numeroPedido = numeroPedido,
                            direccion = direccionPedido,
                            total = totalConfirmado,
                            onVolverHomeClick = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.HOME) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
                }
            }
        }
    }
}
