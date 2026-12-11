# OUR SOUR (EP3)

Aplicación móvil Android + backend para recomendar recetas sin alcohol según los ingredientes del usuario, con catálogo de productos ficticios, carrito, pago **simulado** y panel de administración con métricas. Proyecto académico DSY1105 (Duoc UC). Todos los datos son ficticios.

| Carpeta | Contenido |
|---|---|
| `android/` | App Kotlin + Jetpack Compose (MVVM), Retrofit/OkHttp, Room (caché), CameraX + ML Kit (QR) |
| `backend/` | API REST Spring Boot 4 + Spring Security (JWT) + JPA/Hibernate + MySQL |

**Cadena de conexión:** Pantalla (Composable) → `AppViewModel` → `AppRepository` → `ApiService` (Retrofit) → API REST → MySQL.
La URL del backend para el emulador está en `android/app/build.gradle.kts` (`API_BASE_URL`, `http://10.0.2.2:8081/`).

Ver `android/README.md` y `backend/README.md` para ejecutar cada parte. Sin credenciales reales en el repositorio (las cuentas demo son ficticias).
