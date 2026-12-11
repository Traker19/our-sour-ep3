# OUR SOUR — Aplicación móvil + Backend (DSY1105, Hito 3)

Proyecto académico Duoc UC · Desarrollo de Aplicaciones Móviles. Autor: **Marcelo Pérez**.
Datos 100 % ficticios, pagos simulados, bebidas sin alcohol. No es un producto en producción.

| Carpeta | Contenido |
|---|---|
| `android/` | App Android: Kotlin, Jetpack Compose, MVVM, Room (caché), Retrofit/OkHttp, CameraX + ML Kit (QR) |
| `backend/` | API REST: Java 17, Spring Boot, Spring Security (JWT), JPA/Hibernate, MySQL |

## Cómo se conectan
La app **no** habla con la base de datos: llama por HTTP al backend y solo el backend usa MySQL.

`Pantalla (Composable) → AppViewModel → AppRepository → ApiService (Retrofit) → backend → MySQL`

La URL del backend está en `android/app/build.gradle.kts` (`API_BASE_URL = http://10.0.2.2:8081/`).
`10.0.2.2` es la dirección con que el emulador Android ve el PC donde corre el backend.

## Ejecutar
- Backend: ver `backend/README.md` (necesita JDK 17+, MySQL y variables de entorno; no hay credenciales en el código).
- App: abrir `android/` en Android Studio y ejecutar en un emulador (API 35+) con el backend encendido.
- El APK release firmado se entrega aparte (no se versiona la clave de firma).
