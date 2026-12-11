# Integración Android EP3 — evidencia y defensa

## Alcance y estado

Implementación en `feature/integracion-backend-ep3`, sobre la aplicación Compose existente. Se conservaron tema negro/dorado, pantallas, navegación existente, Room y lector QR. No se creó otro frontend. No se modificaron backend ni `API_CONTRACT_EP3.md`, versiones Android/Gradle/Kotlin/Java, firma definitiva ni Git remoto.

**Verificado:** compilación Debug/Release, pruebas unitarias de ambas variantes, persistencia Room y Keystore en emulador, instalación y renderizado de login. **No equivale a aceptación integral contra MySQL:** durante esta verificación `http://localhost:8081/api/productos` no respondió (`curl`, HTTP 000). La prueba cliente-servidor completa con el backend y su dataset corresponde a la validación conjunta pendiente; los tests HTTP aquí usan MockWebServer con datos inequívocamente ficticios, no respuestas presentadas como si provinieran de MySQL.

Toda la demostración es académica: bebidas **sin alcohol**, direcciones y usuarios ficticios, pago exclusivamente `SIMULADO`, sin pasarela ni captura de tarjetas.

## Arquitectura y trazabilidad

| Flujo | Pantallas/clases activas | Autoridad y persistencia | Prueba |
|---|---|---|---|
| Registro/login | `LoginScreen`, `RegistroScreen`, `AuthRepository`, `ApiService` | POST `/api/auth/registro`, `/api/auth/login`; rol/ID únicamente del servidor. Se eliminaron accesos demo locales activos. El VM antiguo ya no puede autorizar. | `loginUsesServerRoleAndProtectedCallsSendBearer`, `legacyLoginCannotGrantLocalAuthority` |
| Restaurar sesión | `LoginScreen`, `AuthRepository.restore` | Antes de navegar se valida GET `/api/perfil`; no basta tener rol/token local. Fallo de restauración visible y sin acceso. | `storedSessionRequiresServerProfileValidationBeforeRestore` |
| Sesión segura | `KeystoreSession`, `SessionCipher` | AES-GCM con clave Android Keystore; archivo cifrado en `noBackupFilesDir`. Sin contraseñas persistidas ni interceptor de logs. Backup general deshabilitado. | `sessionEncryptionRoundTripsWithoutPlaintext`, `keystoreSessionRestoresCiphertextAndClears` |
| Errores/sesión vencida | `ApiClient`, `apiError`, `AppViewModel`, guardias de `MainActivity` | Bearer en requests protegidos. HTTP 401 elimina sesión vigente y vuelve al login. Respuesta 401 de una petición antigua no borra un login posterior. HTTP 400/403/404/409/500 y red producen mensajes visibles, no éxito local. | `unauthorizedClearsSessionAndDoesNotRetryPurchase`, `staleUnauthorizedResponseCannotClearNewLoginSession`, `everyHttpFailureHasVisibleSafeMessage` |
| Ingredientes/frecuentes | `IngredientsScreen`, `AppViewModel.select`, `AppRepository`, `RoomCache` | GET `/api/ingredientes`, IDs, clasificación y disponibilidad reales. Selección persistida con clave `selection:<usuarioId>`; lista deduplicada. | `frequentSelectionIsIsolatedByUser`, `selectionPersistsForLoggedInUserAndRemoteErrorsAreVisible`, `frequentSelectionSurvivesRoomReopenAndIsolatedUsers` |
| Recomendación | `RecipesScreen`, `AppViewModel.search` | POST `/api/recomendaciones` con `{ingredientes:[IDs]}`; no se vuelve a calcular compatibilidad por cadenas. Se preservan orden y porcentaje del servidor. Acceso «Ver recetas» del inicio lleva a selección/búsqueda. | `recommendationUsesIdsAndExplicitProductAssociation` |
| Detalle/faltantes | `RecipeDetailScreen`, `AppViewModel.detail` | Ruta existente conserva su forma; el argumento ahora transporta ID, no nombre. GET `/api/recetas/{id}` y `/ingredientes` (ingrediente anidado, `cantidad`, `unidadMedida`). Dosificación completa, faltantes por selección de IDs y productoId explícito. POST `/consulta` separado de búsquedas. | `recipeDetailReadsNestedIngredientAndRecordsViewSeparately` |
| Faltantes → carrito | `RecipeDetailScreen`, callbacks de `MainActivity` | Solo `productoId` asociado de ingredientes faltantes, nunca coincidencia por nombre. Sin producto asociado se informa y no se inventa una línea comprable. | Asociación explícita y cantidades verificadas en test de recomendación; recorrido visual completo pendiente. |
| Catálogo/cache | `ProductsScreen`, `ProductosViewModel`, `AppRepository` | GET `/api/productos`; descripción/precio/stock/disponibilidad. Room conserva JSON de DTOs completos. Un error no se convierte silenciosamente en éxito de caché: aviso «Caché local · datos no confirmados» y error visible. Viejas semillas Room no se usan como IDs remotos ni se reinsertan. | `catalogCacheRetainsServerDescriptionAndStock` |
| Cantidades/carrito | `CartScreen`, `ItemCarrito`, `MainActivity` | ID estable, controles +/−, eliminar, límite al stock recibido y a 999 unidades. El servidor revalida stock y precios al comprar. | Contrato IDs/cantidad en test de pedido; controles Compose pendientes de aceptación visual. |
| Despacho/pago/pedido | `ShippingScreen`, `PaymentScreen`, `AppViewModel.pay`, `AppRepository.order` | Un POST `/api/pedidos` con productos/ID/cantidad, dirección, `metodoPago:"SIMULADO"`, `pagoExitoso` explícito. No llama al descuento Room ni genera número local. Confirmación usa ID, dirección y total devueltos por servidor. | `orderSendsExplicitMockPaymentAndUsesServerTotals`, `doublePaymentClickCreatesOnlyOneServerOrder`, `rejectedPaymentIsExplicitAndDoesNotBecomeSuccess` |
| Compra incierta | `ApiClient`, `AppViewModel`, `PaymentScreen` | Sin reintentos de conexión ni redirects automáticos. Pago bloqueado durante envío. Tras IOException se exige revisar «Mis pedidos» antes de otro envío. No hay garantía de idempotencia distribuida: el API no proporciona clave idempotente. | Un request pese a doble pulsación y pese a HTTP 401. |
| Mis pedidos | `MyOrdersScreen`, `AppViewModel.loadOrders` | GET `/api/pedidos/mis-pedidos`; muestra ID, estado, fecha, dirección, subtotal, despacho, total y líneas. Cancelación de trabajo al cambiar identidad evita que un resultado antiguo repueble la nueva sesión. | Deserialización de pedido/importe y seguridad en unit tests; propiedad/persistencia MySQL a verificar conjuntamente. |
| CRUD productos | `AdminProductsScreen`, `ProductosViewModel` | POST/PUT/DELETE remotos; descripción, disponibilidad, nombre, precio y stock. Después de escribir se vuelve a leer el catálogo remoto. | `adminProductCrudUsesServerIdsAndMetricsHaveFourGroups` |
| CRUD ingredientes | `AdminIngredientsScreen`, ruta `admin_ingredients` | POST/PUT/DELETE remotos; clasificación, disponibilidad y productoId opcional explícito. Lectura posterior tras cambios. | `adminIngredientCrudPreservesClassificationAndProductId` |
| CRUD recetas/dosis | `AdminRecipesScreen`, `RecetasViewModel`, `AdminRecipeDosesScreen` | CRUD de metadatos remoto. Campo antes llamado ingredientes ahora es descripción; no se presenta como una relación persistida. Se preservan tiempo/disponibilidad de una receta existente; una nueva usa 5 minutos y disponible=true explícitos. Botón «Dosificación» lista relaciones y permite añadir ingrediente/ID, cantidad/unidad. | Update y contrato anidado probados; límite relacional explicado abajo. |
| Métricas admin | `AdminStatisticsScreen`, `AppViewModel.loadMetrics` | GET `/api/admin/metricas`; ingredientes seleccionados, combinaciones de IDs, recetas consultadas y tendencias. El ranking ya no procede de consultas Room locales. | Cuatro grupos deserializados y comprobados en test de admin. |
| QR | `QrScannerScreen` existente | Código CameraX/ML Kit conservado sin cambios. No se inventó contrato de QR comercial. | Permiso/lectura física pendientes; no se afirma que se haya escaneado un QR. |

## Room y migración

- Base `oursour_database`, versión **6**, con cadena previa 1→2→3→4→5 conservada y migración **5→6 no destructiva**.
- Nueva tabla `api_cache(cacheKey TEXT PRIMARY KEY, json TEXT)` para catálogo remoto y selección frecuente por usuario. Columnas adicionales de presentación en productos: descripción y disponibilidad con defaults explícitos.
- Tablas/DAOs anteriores se conservan. Los usuarios locales antiguos no autorizan login remoto; su existencia no concede roles. El DAO de compra local sigue como código histórico, pero no está en el recorrido de pago.
- Prueba de migración crea esquema v5 con un producto ficticio, ejecuta Room 5→6, valida esquema final y conserva stock; después escribe/lee la caché. Prueba de persistencia cierra/reabre una base real y comprueba dos usuarios aislados.
- No se certifican aquí todas las bases históricas reales 1/2/3/4 ni recuperación de un proceso muerto durante compra.

## Conectividad Debug y Release de demostración

- URL única: `BuildConfig.API_BASE_URL = "http://10.0.2.2:8081/"` en `app/build.gradle.kts`.
- `INTERNET` declarado. `network_security_config.xml` prohíbe HTTP por defecto y autoriza **solo dominio exacto 10.0.2.2, sin subdominios**.
- La excepción está deliberadamente en `main` y por eso funciona en **Debug y Release de demo**, no solo Debug. No se usó `usesCleartextTraffic=true` general ni un TrustManager inseguro.
- `10.0.2.2` apunta al host desde el emulador; no sirve tal cual para un teléfono físico. Para producción: HTTPS real, quitar la excepción y configurar URL aprobada. No ampliar seguridad global como atajo.
- Release generado **sin firma definitiva**, no publicable ni instalable como APK firmado final.

## Ejecución y evidencia real

En Git Bash, desde el repositorio Android, sin modificar versiones:

```bash
export JAVA_HOME='C:/Users/marcelo/AppData/Local/Programs/Eclipse Adoptium/jdk-17.0.19.10-hotspot'
./gradlew test assembleDebug assembleRelease connectedDebugAndroidTest --console=plain
```

Resultado final registrado en `ep3-verificacion-final.log` (log ignorado por Git):

```text
Starting 4 tests on Medium_Phone_API_37.0(AVD) - 17
Finished 4 tests on Medium_Phone_API_37.0(AVD) - 17
> Task :app:testReleaseUnitTest
> Task :app:test
BUILD SUCCESSFUL in 1m 25s
136 actionable tasks: 28 executed, 108 up-to-date
```

Conteos leídos programáticamente de XML Gradle:

- **Debug: 18 unit tests, 0 fallos/errores** = 15 `Ep3IntegrationTest`, 2 `AppViewModelTest`, 1 ejemplo existente.
- **Release: los mismos 18 unit tests, 0 fallos/errores**.
- **Emulador: 4 pruebas instrumentadas, 0 fallos/errores** = 3 persistencia/migración/Keystore y ejemplo existente.
- Reportes: `app/build/reports/tests/testDebugUnitTest/`, `testReleaseUnitTest/`, `app/build/reports/androidTests/connected/debug/`.
- `git diff --check`: sin errores de espacios; Git avisa conversión LF→CRLF, no fallo de compilación.
- APK Debug instalado explícitamente mediante `adb install -r` y actividad iniciada. Login negro/dorado renderizado y revisado en captura `android-ep3-login.png`, ubicada en scratch `oursour-ep3-audit` del entorno de trabajo. Esto no constituye login remoto exitoso.

Artefactos y SHA-256 calculados sobre los APK finales:

| APK | Bytes | SHA-256 |
|---|---:|---|
| `app/build/outputs/apk/debug/app-debug.apk` | 98484892 | `d2c9caff15ebd9aa202551c331b608a959001712d677799b1ef1d499ad06db8d` |
| `app/build/outputs/apk/release/app-release-unsigned.apk` | 71255079 | `d80e53496305eef70d4044430b7506da563667fdcdfa6ce1d664ef9e98e535c9` |

### RED → GREEN

Logs conservados en la raíz, ignorados por Git: `ep3-red-auth.log`→`ep3-green-auth.log`, `ep3-red-recommendation.log`→`ep3-green-recommendation.log`, `ep3-red-order.log`→`ep3-green-order.log`, `ep3-red-cache-admin.log`→`ep3-green-cache-admin.log`, `ep3-red-recipe.log`→`ep3-green-recipe.log`, `ep3-red-viewmodel.log`→`ep3-green-viewmodel.log`, `ep3-red-selection.log`→`ep3-green-selection.log`, `ep3-red-profile-ingredient.log`→`ep3-green-profile-ingredient.log`.

Las primeras pruebas de APIs nuevas fallaron por clases/métodos aún ausentes; no se presentan como aserciones de negocio fallidas. Las regresiones de login legado y sesión concurrente sí se observaron con **AssertionError** antes del cambio (`ep3-red-legacy.log`, `ep3-red-session-race.log`) y pasan en la suite final. Hubo un error de sincronización del test asíncrono que se corrigió esperando el resultado HTTP real, no cambiando las aserciones. Pruebas instrumentadas añadidas como validación de adaptadores ya implementados; no se afirma cobertura RED→GREEN de cada composable ni del 100 % del código nuevo.

## Discrepancias y pendientes explícitos para validación conjunta

1. **Dosificación administrativa limitada por contrato real existente:** `RecetaIngredienteController` ofrece GET/POST únicamente; el servicio rechaza duplicados y no tiene PUT/DELETE. La UI permite leer y añadir, y declara que editar/eliminar relaciones no está disponible. No se alteró backend/contrato ni se simulan cambios que no persisten. Confirmar ampliación antes de exigir edición/eliminación de cantidades existentes.
2. **E2E real pendiente:** con backend+MySQL activos y dataset ficticio sin alcohol, verificar registro→login→ingredientes/favoritos→recomendación→detalle/faltantes→carrito/cantidades→dirección ficticia→pago rechazado y exitoso→confirmación→Mis pedidos; releer MySQL/HTTP para demostrar descuento único y ausencia de pedido en rechazo. MockWebServer no prueba transacciones del servidor.
3. **Interfaz conserva importes CLP enteros de la app original:** catálogos/carrito/confirmación usan Int y conversión de precio/total; el DTO recibe números decimales. Usar dataset de CLP enteros en esta demo. Si se aceptan fracciones/importes grandes, migrar presentación y cálculo a BigDecimal/Long sin truncado antes de habilitar ese alcance. El total contractual servidor sigue siendo autoridad, pero una fracción no está representada fielmente por la UI actual.
4. IDs remotos son Long en DTOs y favoritos; las entidades/presentación heredadas de producto/receta usan Int. Dataset de demo debe permanecer dentro del rango Int. No se certifica un catálogo con IDs fuera de ese rango.
5. Carrito/dirección se conservan en estado de pantalla, no como carrito durable. Tras recreación/proceso muerto, recuperar pedidos desde servidor; no prometer recuperación automática del carrito ni exactamente-una-vez distribuido.
6. Probar visualmente todas las pantallas cliente/admin con el servidor activo, fallos reales 403/409, rotación durante pago y aislamiento de historial entre cuentas. El build, pruebas de protocolo y pruebas Room no sustituyen esas aceptaciones.
7. QR físico/permiso denegado y firma final quedan pendientes. No se añadieron secretos, claves de firma definitivas, credenciales privadas, push ni merge.

## Preguntas de defensa

- **¿Por qué Room y Retrofit?** Retrofit habla con la autoridad de identidad, catálogo, recomendación, métricas y pedido; Room conserva DTOs de catálogo y frecuentes por usuario sin convertir caché en autoridad.
- **¿Cómo se enlaza un faltante con un producto?** Por `productoId` contractual, nunca por texto o coincidencia parcial.
- **¿Quién descuenta stock y calcula el pedido?** Solo el backend en su transacción. Android envía IDs/cantidades y muestra el resultado; no llama al descuento Room.
- **¿Se cobran tarjetas?** No. Se envía `SIMULADO` y un resultado ficticio explícito. No hay pasarela ni datos bancarios.
- **¿Qué ocurre si falla la red durante la compra?** No se reintenta automáticamente; se advierte resultado incierto y se consulta historial antes de una nueva compra.
- **¿Se puede entrar como admin cambiando un dato local?** El camino de login/restauración exige servidor y los endpoints deben aplicar sus roles; la guardia de navegación no reemplaza autorización del backend.
- **¿Está todo certificado?** No. Se separa evidencia de compilación/protocolo/persistencia de la aceptación MySQL/HTTP/UI todavía pendiente.
