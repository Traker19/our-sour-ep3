# OUR SOUR EP3 — mapa del código para la defensa y programación en vivo

## 1. Qué estamos preparando realmente

No basta con saber definir MVVM: debes abrir el archivo correcto, mostrar la llamada que conecta dos capas, explicar los datos que pasan y comprobar un cambio pequeño. Esta guía utiliza nombres leídos del código real, no un ejemplo distinto de tu proyecto.

**Prioridad acordada:** cerrar los pendientes funcionales y visuales, estabilizar la versión y después estudiar esa misma versión. No grabar el video ni firmar como entrega definitiva mientras la aceptación siga abierta.

### Los cuatro entregables oficiales

| Entregable | Estado honesto |
|---|---|
| Fuentes backend terminadas | Código integrado y probado contra MySQL; defectos revisados corregidos. La aceptación conjunta final sigue abierta: no se declara 100% solo por pasar tests. |
| Fuentes Android terminadas | Conexión real y Room probados. Se están cerrando ajustes visuales y aceptación administrativa; no se declara 100% todavía. |
| Video máximo 7 minutos | Lo realiza Marcelo; el guion existente no equivale a video entregado. |
| APK Release firmado | Release compila, sigue sin firma definitiva por decisión del usuario. No se creó keystore ni se firmó. |

La entrega es el lunes 30 de noviembre de 2026 antes de las 19:00, aunque la defensa pueda ser el martes. La instrucción aportada asigna 6% a fuentes, 6% a video, 6% a preguntas y 12% a programación en vivo.

## 2. Dónde abrir cada proyecto

**Android Studio:**

`C:/Users/marcelo/OneDrive/Escritorio/P. movil terminado/MyApplication`

**Backend Java/Spring Boot:**

`C:/Users/marcelo/Projects/our-sour-ep3/backend`

Rutas Android siguientes relativas a:

`app/src/main/java/com/example/myapplication/`

Rutas Java siguientes relativas a:

`src/main/java/com/oursour/backend/`

En Android Studio usa **Shift dos veces** para buscar el nombre de la clase/archivo y **Ctrl+F** para localizar la función dentro. También puedes Ctrl+clic sobre una llamada para ir a su definición. Aprende nombres y recorridos, no números de línea: estos cambian con las correcciones.

## 3. Primera pregunta: «¿Qué hace @Composable?»

### Respuesta corta que puedes explicar

«Marca una función que participa en la construcción de la interfaz con Jetpack Compose. La pantalla describe qué mostrar según el estado actual; Compose puede volver a ejecutarla cuando cambia el estado. No es lo que guarda directamente un producto en MySQL».

### Qué mostrar en tu proyecto

Abre `view/AdminProductsScreen.kt` y busca:

```kotlin
@Composable
fun AdminProductsScreen(
```

Luego localiza el botón y su `onClick`, y busca:

```kotlin
productosViewModel.agregarProducto(
```

**Explicación:** el composable presenta el formulario, convierte/valida nombre, precio y stock, y comunica la acción al ViewModel. `@Composable` no significa «Activity», no es un endpoint y no convierte automáticamente una operación en asíncrona.

**Posible repregunta:** «¿Por qué puede ejecutarse otra vez?» Porque los estados observados cambian y Compose recompone las partes necesarias. No significa que deba insertarse un producto cada vez que se dibuja una pantalla; la inserción se dispara desde el evento de botón.

## 4. Segunda pregunta: «¿Qué es un ViewModel y dónde está conectado?»

### Respuesta corta

«Conserva y coordina estado y acciones de presentación, separado de la descripción visual. En mi proyecto, el de productos llama a la API a través de la integración existente y actualiza el estado que la pantalla observa. No es la base de datos ni una pantalla».

### Tres lugares que debes mostrar, en orden

**A. Creación de la integración principal — `MainActivity.kt`**

Busca `ViewModelProvider` y `AppViewModel(repository, sessionStore)`:

```kotlin
AppViewModel(repository, sessionStore)
```

Aquí se le proporcionan el repositorio y el almacén de sesión. El repositorio ya conoce el cliente API y la caché Room.

**B. Obtención del ViewModel de productos — `MainActivity.kt`**

Busca `// VIEWMODELS`:

```kotlin
val productosViewModel: ProductosViewModel =
    viewModel(factory = productosFactory)
```

La factory se crea con `ProductosViewModelFactory(ep3)`. Su implementación está al final de `viewmodel/ProductosViewModel.kt` y devuelve `ProductosViewModel(ep3)`.

**C. Entrega de esa instancia a la pantalla — `MainActivity.kt`**

Busca `composable("admin_products")` y:

```kotlin
AdminProductsScreen(
    productosViewModel = productosViewModel,
```

Esta es una respuesta concreta a «muéstrame dónde conectas la pantalla con el ViewModel». Muestra el parámetro en MainActivity y luego la firma de AdminProductsScreen que lo recibe.

**Evita estas respuestas:** «se conecta porque se llama ViewModel», «lo hace Composable» o «está en cualquier archivo de la carpeta viewmodel». Debes señalar las llamadas reales.

**Límite importante:** un ViewModel ayuda con recreaciones de Activity, pero no garantiza conservar todos los datos si Android mata el proceso. Los pedidos están en el servidor; el carrito actual tiene límites de persistencia documentados.

## 5. Pregunta clave: «Muéstrame dónde agregas productos a la base de datos»

### Recorrido completo real

```text
AdminProductsScreen: botón Agregar producto
    ↓
ProductosViewModel.agregarProducto(...)
    ↓
ApiService.createProduct(ProductDto(...))
    ↓ HTTP POST /api/productos
ProductoController.registrar(...)
    ↓
ProductoService.registrarProducto(...)
    ↓
productoRepository.save(producto)
    ↓ JPA/Hibernate
MySQL: tabla productos
```

### Qué abrir y qué explicar en cada paso

| Paso | Archivo y símbolo exacto | Qué debes decir |
|---|---|---|
| Botón | Android `view/AdminProductsScreen.kt`, `onClick` / `agregarProducto` | Lee campos, valida su formato y dispara la acción; no ejecuta SQL. |
| Acción | Android `viewmodel/ProductosViewModel.kt`, `agregarProducto` | Revisa datos básicos, lanza la acción asíncrona y llama al API; después vuelve a leer el catálogo. |
| Petición | Android `data/remote/ApiService.kt`, `createProduct` | `@POST("api/productos")` define ruta y método; `@Body` envía el DTO como JSON. |
| Conexión HTTP | Android `data/remote/ApiService.kt`, `ApiClient.create` | Construye Retrofit/OkHttp, configura URL e interceptor Bearer. No es la conexión JDBC de MySQL. |
| Recepción | Java `controller/ProductoController.java`, `registrar` | Recibe JSON con `@RequestBody`, exige ADMIN y delega al servicio; devuelve 201. |
| Reglas y escritura | Java `service/ProductoService.java`, `registrarProducto` | Valida nombre/precio/stock, evita duplicados, deja que servidor genere ID/versión y llama a `save`. |
| Persistencia | Java `repository/ProductoRepository.java` | Extiende `JpaRepository<Producto, Long>`; `save` es heredado, no tienes que encontrar un método escrito manualmente con ese nombre aquí. |
| Tabla | Java `model/Producto.java` | `@Entity`, `@Table(name="productos")`, campos/ID y `@Version` describen el mapeo persistente. |

### Fragmentos actuales más importantes

**Android, `ProductosViewModel.agregarProducto`:**

```kotlin
ep3.action {
    ep3.repository.api.createProduct(
        ProductDto(null, nombre.trim(), descripcion, precio.toDouble(), stock, disponible)
    )
    ep3.products.value = ep3.repository.refreshProducts()
}
```

**Android, `ApiService`:**

```kotlin
@POST("api/productos")
suspend fun createProduct(@Body product: ProductDto): ProductDto
```

**Backend, `ProductoController`:**

```java
@PostMapping
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Producto> registrar(@RequestBody Producto producto) {
    Producto nuevo = productoService.registrarProducto(producto);
    return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
}
```

**Backend, final de `ProductoService.registrarProducto`:**

```java
return productoRepository.save(producto);
```

**Respuesta oral recomendada:** «La acción empieza en este botón y pasa al ViewModel; Retrofit hace POST al controlador. El servicio aplica las reglas y esta llamada save de JpaRepository persiste el producto mediante JPA/Hibernate en MySQL. Después la app vuelve a consultar el catálogo».

### Dos matices que sí importan para defender el código

1. La implementación actual de `ProductosViewModel` usa `ep3.repository.api` para las escrituras. No afirmes que existe un método `AppRepository.agregarProducto()` que no está en el código. El patrón Repository es una frontera útil, pero la separación actual no es absoluta en todas las operaciones.
2. Un `ProductDto` puede llevar ID null al crear: el servidor genera la identidad. Para editar, se conserva la versión consultada; una versión obsoleta recibe 409 en vez de sobrescribir stock de una compra reciente.

## 6. «¿Y dónde usas la base local Room?»

No confundas la antigua función `ProductoDao.insertarProducto` con el recorrido activo que crea productos remotos.

| Qué mostrar | Lugar real |
|---|---|
| Construir SQLite/Room | `MainActivity.kt`, `Room.databaseBuilder` y `.addMigrations(...)` |
| Adaptador de caché | `data/local/ApiCache.kt`, `RoomCache` |
| Escribir una entrada local | `ApiCacheDao.put`, anotado `@Insert(onConflict = REPLACE)` |
| Leer catálogo remoto y cachearlo | `data/remote/AppRepository.kt`, `refreshProducts()` |
| Guardar ingredientes frecuentes | `AppRepository.saveSelection(userId, ids)` |
| Separar usuarios | Clave de caché `selection:$userId` |

**Respuesta corta:** «MySQL decide el catálogo, identidad y pedidos. Room guarda una caché y los ingredientes frecuentes en el dispositivo. No volvemos a descontar stock en Room cuando el backend ya confirmó una compra».

## 7. Mapa para las siguientes preguntas del profesor

| Si te pide… | Empieza aquí | Continúa aquí |
|---|---|---|
| Encontrar la URL del backend | `app/build.gradle.kts`, `API_BASE_URL` | `ApiClient.create` / `baseUrl(url)` |
| Explicar login y JWT | `AuthRepository.login` en `ApiService.kt` | `AuthController.login`, `UsuarioService`, `JwtService` |
| Mostrar envío del token | `ApiClient.create`, `Authorization` | `SecurityConfig` en Java |
| Mostrar almacenamiento seguro de sesión | `data/remote/KeystoreSession.kt`, clase `KeystoreSession` | `SessionCipher` y validación `/api/perfil` al restaurar |
| Mostrar ingredientes frecuentes | `AppViewModel.select` | `AppRepository.saveSelection` → RoomCache → ApiCacheDao |
| Mostrar búsqueda de recetas | `AppViewModel.search` | `AppRepository.recommend` → POST `/api/recomendaciones` → `RecomendacionService` |
| Explicar ingredientes faltantes | `RecommendationDto.faltantesDetalle` / `missingProductIds()` | `RecipeDetailScreen` y asociación `productoId` |
| Mostrar creación de pedido | `AppViewModel.pay` | `AppRepository.order` → `ApiService.order` → `PedidoService.crearPedido` |
| Mostrar descuento de stock | Java `PedidoService.crearPedido` | `ProductoRepository.buscarPorIdConBloqueo`, `setStock` y transacción |
| Mostrar métricas | `AppViewModel.loadMetrics` | GET `/api/admin/metricas` → `MetricaService.obtener` |
| Cambiar texto de un botón | Composable de la pantalla correspondiente | Su `Text`, no el servicio Java |
| Cambiar una regla de negocio | Servicio backend responsable | Su prueba y el contrato que Android utiliza |

Las rutas de esta tabla se contrastaron con el árbol actual. Esta guía no incluye contraseñas ni tokens.

## 8. Primera práctica: sin modificar nada

Haz esto con el proyecto abierto:

1. Encuentra `AdminProductsScreen` y señala el `@Composable`.
2. Encuentra el `onClick` que agrega un producto.
3. Salta a `ProductosViewModel.agregarProducto` y explica el DTO que envía.
4. Abre `ApiService.createProduct` y di qué método/ruta HTTP usa.
5. Abre `ProductoController.registrar` y encuentra la restricción ADMIN.
6. Abre `ProductoService.registrarProducto` y señala `productoRepository.save`.
7. Abre `ProductoRepository` y explica por qué no necesitas escribir manualmente save.
8. Abre `Producto.java` y encuentra el nombre de la tabla.

**Condición de éxito:** puedes recorrerlo y explicarlo sin buscar una respuesta en otro chat. No hace falta memorizar todo el proyecto para empezar.

## 9. Después: programación en vivo guiada

Trabajar en una rama local de práctica y con datos ficticios, nunca romper la versión de presentación ni modificar master para ensayar.

Orden propuesto, una práctica por vez:

1. Cambiar una etiqueta de la pantalla y compilar; explicar por qué el backend no cambia.
2. Añadir una validación del nombre del producto con una prueba primero; comprobar rechazo sin guardar en MySQL. Validar en servidor aunque también se mejore el formulario.
3. Encontrar y cambiar temporalmente el umbral de despacho con pruebas de frontera; después restaurar la regla aprobada.
4. Crear una receta ficticia sin alcohol y verificar selección parcial, dosificación y producto faltante asociado.
5. Explicar una compra concurrente y mostrar el test que evita vender dos veces la última unidad.

No realizar todos estos cambios de golpe. Primero localizar, luego explicar, luego modificar, probar y revisar el diff. Para una pregunta del profesor, es mejor mostrar con precisión el recorrido que responder con una definición memorizada que contradiga tu código.

## 10. Qué no afirmar en la defensa

- Que `@Composable` guarda directamente en MySQL.
- Que ViewModel es lo mismo que Model/Entity o que una base de datos.
- Que la UI autoriza por sí sola un rol ADMIN.
- Que Retrofit conecta directamente a MySQL.
- Que Room y MySQL deben descontar ambos el mismo pedido.
- Que un test de MockWebServer prueba la transacción real de MySQL.
- Que el video/Release firmado existen si aún están pendientes.
- Que cada clase está perfectamente separada si hay accesos directos al API en el código actual.

La guía general de conceptos sigue en `GUIA_DEFENSA_Y_EJERCICIOS.md`; este mapa es el punto de partida para encontrar TU código.
