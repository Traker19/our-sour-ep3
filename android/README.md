# OUR SOUR — Android, Evaluación Parcial 3

Aplicación académica Kotlin/Compose sobre el diseño negro/dorado aprobado. La demostración utiliza exclusivamente usuarios, direcciones y productos ficticios SIN ALCOHOL. Pago simulado, sin pasarela ni datos bancarios.

## Estado real

Integración local Android → Retrofit → Spring Boot → MySQL comprobada en emulador. Room conserva caché y selección frecuente por usuario. Se mantienen CameraX/ML Kit y las pantallas originales; se añadieron historial y administración de ingredientes/dosis. **No es una entrega final:** falta firma definitiva del APK, video final, prueba QR física y cierre de aceptación/revisión.

Las pruebas y límites actuales están en `C:/Users/marcelo/Projects/our-sour-ep3/docs/REANUDACION_VERIFICADA.md` y `docs/IMPLEMENTACION_EP3.md`. No interpretar los resultados históricos de ese segundo documento como conteos actuales.

## Tecnologías y requisitos

- Java 17, Kotlin 2.0.21, Android Gradle Plugin 8.13.2, Gradle 8.13, Compose Material 3.
- Room/SQLite v6, Retrofit/OkHttp/Gson, Coroutines/Flow, Android Keystore.
- Android Studio con SDK correspondiente al proyecto; minSdk 35. El emulador usado es `Medium_Phone_API_37.0`.
- Backend Spring Boot 4.0.9 y MySQL de demostración aislado.

No se cambiaron esas versiones para la integración. No usar Java 8 por accidente desde el PATH: verificar JAVA_HOME y `./gradlew --version`.

## Ejecución local

1. Abrir este proyecto en Android Studio y sincronizar Gradle.
2. Arrancar Docker Desktop y la demo desde otra terminal:

```bash
python 'C:/Users/marcelo/Projects/our-sour-ep3/scripts/start_demo_mysql.py'
python 'C:/Users/marcelo/Projects/our-sour-ep3/scripts/run_demo_backend.py'
```

El segundo comando mantiene el API ejecutándose. MySQL demo usa `127.0.0.1:13361`, schema `oursour_ep3_demo`; no apunta a la base privada original. Los secretos nuevos de infraestructura quedan fuera de Git en `.runtime` del workspace backend; no copiarlos ni grabarlos.

3. Iniciar un emulador Android compatible y ejecutar la app. `BuildConfig.API_BASE_URL` se configura centralmente en `app/build.gradle.kts`: `http://10.0.2.2:8081/`.
4. Registrar una cuenta ficticia `@example.test` o usar las cuentas públicas de demostración documentadas en el README backend. Nunca ingresar información personal, tarjetas ni credenciales reales.

`10.0.2.2` solo sirve desde el emulador. Un teléfono físico requiere URL accesible aprobada y configuración de red específica; no usar localhost para alcanzar el PC. El XML de red permite HTTP únicamente al host de demo del emulador. Fuera de esa demo, utilizar HTTPS sin desactivar controles globales.

## Arquitectura y autoridad

- `MainActivity`/pantallas Compose → `Ep3ViewModel` → `Ep3Repository`/`AuthRepository` → `Ep3Api` → backend.
- `Ep3Repository` → `RoomCache` → `api_cache` para catálogo y frecuentes con clave por ID de usuario.
- El servidor autentica, decide roles, calcula recomendaciones/precios/despacho y persiste pedidos/stock. La app no descuenta Room de nuevo tras comprar.
- El JWT se cifra con Android Keystore y no se conserva contraseña. Restaurar sesión exige validar `/api/perfil`.
- `ProductDto.version` conserva la versión del producto para edición administrativa: HTTP 409 indica que cambió el inventario; recargar antes de editar.

## Pruebas reproducibles

Con API demo y emulador activos:

```bash
./gradlew test assembleDebug assembleRelease connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.liveEp3=true --console=plain
```

Sin `liveEp3=true`, la prueba de red real se omite explícitamente. MockWebServer comprueba contratos/errores; no sustituye la prueba con MySQL. `Ep3LiveBackendTest` ejecuta Retrofit real, recomendación, faltantes, pago rechazado/exitoso, historial, stock y métricas. Las instrumentadas también verifican Room/migración/Keystore/tema y controles de carrito.

Verificar resultados XML y no sumar Debug/Release como pruebas distintas de negocio. El agregador `C:/Users/marcelo/Projects/our-sour-ep3/scripts/collect_test_results.py` falla si la prueba en vivo se omitió.

## APK y límites

- Debug: `app/build/outputs/apk/debug/app-debug.apk`, firmado con clave de depuración, NO equivale a Release firmado final.
- Release: `app/build/outputs/apk/release/app-release-unsigned.apk`, todavía sin firma definitiva. No entregarlo como firmado.
- Firma final requiere intervención del usuario. No almacenar `.jks`, `.keystore`, contraseñas, tokens ni archivos privados en Git.
- Carrito/dirección no son durables frente a muerte de proceso. Pedidos sí se recuperan del servidor; una respuesta de compra incierta no se reintenta automáticamente.
- Interfaz de importes enteros CLP e IDs heredados Int: no se declara soporte de importes fraccionarios/extremos.
- Dosificación administrativa permite agregar/consultar, no editar/eliminar relaciones todavía.
- QR conservado, prueba física pendiente.

## Defensa y entrega

Matriz, guía de estudio, ejercicios, modelo y guion están en `C:/Users/marcelo/Projects/our-sour-ep3/docs`. El video debe durar como máximo siete minutos y mostrar exclusivamente funciones comprobadas. La entrega oficial es el lunes 30 de noviembre de 2026 antes de las 19:00.

Rama local: `feature/integracion-backend-ep3`; `master` preserva la entrega anterior. No hay autorización implícita de push, merge ni publicación.

Autor: Marcelo / [Traker19](https://github.com/Traker19).
