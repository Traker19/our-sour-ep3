# OUR SOUR EP3 — Fuentes del proyecto

Estos ZIP contienen fuentes, recursos, pruebas y wrappers; no incluyen binarios compilados, secretos de infraestructura, cachés ni evidencias crudas. Cada ZIP tiene una única raíz (`MyApplication/` o `backend/`) que puede abrirse como proyecto. Este documento también se incluye en ambas raíces y tiene prioridad para la ejecución portable sobre los README históricos.

## Estado y alcance

- **APK firmado:** `entrega/apk/OurSour-release-firmado.apk`, Release firmado con un keystore propio del autor (no incluido en los ZIP ni en esta carpeta). Los ZIP de fuentes no contienen APK ni keystore.
- **Video sin voz:** `entrega/video/OUR_SOUR_recorrido_sin_voz.mp4` (6:40, capturas reales del emulador).
- **QR:** probado en celular físico por el autor y en emulador (cámara virtual con un QR de prueba; el video muestra la lectura).
- Datos exclusivamente FICTICIOS, bebidas **SIN ALCOHOL**, pagos **SIMULADO**. Sin cobros reales ni credenciales personales.
- Candidatura con fecha UTC en nombres/manifiestos. Hay trabajo concurrente: después de cualquier cambio de fuentes durante la grabación, el responsable debe regenerar y verificar los paquetes; esta instantánea no congela el proyecto ni constituye aceptación final.
- El empaquetado verifica bytes, rutas, conteos, CRC y SHA-256. **No ejecuta compilación, arranque en frío, pruebas de negocio ni servicios.** Que las fuentes y wrappers estén completos no demuestra una compilación limpia en una máquina nueva.

## Android: abrir y compilar las fuentes

1. Extraer el ZIP Android en una carpeta propia. Abrir `MyApplication/` en Android Studio (Open), no la carpeta que contiene el ZIP.
2. Instalar JDK 17 y seleccionar ese JDK para Gradle en Studio. Instalar Android SDK Platform 36 y las herramientas solicitadas al sincronizar. Proyecto: Gradle 8.13, AGP 8.13.2, Kotlin 2.0.21, minSdk 35, compile/targetSdk 36. No actualizar versiones como atajo.
3. Permitir descargas normales de Gradle y dependencias desde sus repositorios. Se incluyen `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, propiedades del wrapper y catálogo de versiones.
4. `local.properties` se excluye deliberadamente: Android Studio debe generarlo con el SDK de la máquina receptora. No copiar rutas de otro PC. No se necesita ningún archivo privado del autor para el proyecto fuente.
5. Desde PowerShell en la raíz extraída, comprobar `java -version`, `./gradlew.bat --version`; comandos propuestos: `./gradlew.bat testDebugUnitTest assembleDebug` y, para candidato sin firma definitiva, `./gradlew.bat assembleRelease`. Estos comandos **no fueron ejecutados por el empaquetador**. El resultado de Release será unsigned mientras no se configure firma; no distribuirlo como firmado.
6. Para la demo en emulador, levantar por separado el backend en 8081. `app/build.gradle.kts` contiene `http://10.0.2.2:8081/`. `10.0.2.2` es el PC anfitrión visto por el emulador, no una URL de teléfono físico. Mantener la configuración de red restringida incluida; fuera de demo usar HTTPS. Ejecutar en dispositivo/emulador API 35 o superior.
7. Pruebas instrumentadas requieren dispositivo y permisos. La prueba con backend real exige `-Pandroid.testInstrumentationRunnerArguments.liveEp3=true`; sin ese parámetro se omite y no puede contarse como integración aprobada.

## Backend portable: Java 17 + MySQL + variables externas

Extraer el ZIP backend y entrar en `backend/`. Se incluyen `pom.xml`, todo `src/main`, `src/test`, `mvnw`, `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties`. El wrapper es `distributionType=only-script`: **no necesita JAR de wrapper incluido**; descarga Maven 3.10.0. Dependencias Spring Boot 4.0.9 conservadas. Se requiere red para descargas iniciales y JDK 17 en `JAVA_HOME`/PATH. Linux/macOS: `./mvnw`; Windows PowerShell: `./mvnw.cmd`.

No ejecutar los comandos históricos con `C:/Users/...`; no se distribuyen `start_demo_mysql.py` ni `run_demo_backend.py`, ni se depende de sus rutas privadas o de `.runtime`. No se necesita Docker si ya se dispone de un MySQL apropiado. El responsable de la máquina debe aprovisionar una **instancia aislada local de MySQL** y una cuenta exclusiva con contraseña nueva, concediendo permisos solo al esquema de demo; no reutilizar credenciales privadas ni conectarse a bases existentes de trabajo. No ejecutar estas instrucciones contra el servicio que esté grabando otra persona.

### Opción A: perfil demo aislado (para emulador y datos ficticios)

Crear el esquema vacío `oursour_ep3_demo` y la cuenta exclusiva antes de iniciar. El inicializador comprueba exactamente ese nombre y rechaza otro. Usa actualización aditiva del esquema e inserta datos ficticios solo si faltan; **no reinicia inventario/pedidos existentes**. Elegir un puerto MySQL local libre (la URL predeterminada usa 13361). No abrir esta demo a internet: las cuentas ficticias son públicas y están documentadas en el README original.

Configurar en el entorno de **la misma terminal**:

| Variable | Valor que debe proporcionar el receptor |
|---|---|
| `JAVA_HOME` | Carpeta de su JDK 17, sin rutas del autor |
| `SPRING_PROFILES_ACTIVE` | `demo` |
| `PORT` | `8081` para la URL Android incluida |
| `EP3_DB_URL` | `jdbc:mysql://127.0.0.1:13361/oursour_ep3_demo?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC` (ajustar puerto si corresponde; solo loopback demo) |
| `EP3_DB_USER` | Usuario exclusivo que acaba de aprovisionar |
| `EP3_DB_PASSWORD` | Contraseña nueva de esa cuenta, suministrada de forma privada |
| `OUR_SOUR_JWT_SECRET` | Secreto independiente aleatorio, codificado Base64, que decodifique a por lo menos 32 bytes; no una contraseña escrita en Base64 |

Usar un gestor de secretos o entrada oculta. No pegar secretos en comandos grabados, historial, README o archivos del ZIP. En PowerShell se pueden introducir los dos valores secretos sin eco (los valores pasan al proceso como variables de entorno):

```powershell
$env:EP3_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password MySQL demo propia' -AsSecureString)).Password
$env:OUR_SOUR_JWT_SECRET = [System.Net.NetworkCredential]::new('', (Read-Host 'Secreto JWT aleatorio Base64 propio' -AsSecureString)).Password
./mvnw.cmd -DskipTests package
./mvnw.cmd spring-boot:run
```

Las demás variables de la tabla también deben definirse antes. No mostrar el entorno completo ni activar trazas con secretos. `-DskipTests` no equivale a aprobar pruebas. La API demo se enlaza a `127.0.0.1`; verificar manualmente `http://127.0.0.1:8081/api/estado` después del arranque. Aquí no se afirma haber ejecutado esos comandos en una extracción limpia.

### Opción B: perfil normal y esquema previamente gestionado

Sin activar `demo`, suministrar `OUR_SOUR_DB_URL`, `OUR_SOUR_DB_USER`, `OUR_SOUR_DB_PASSWORD` y `OUR_SOUR_JWT_SECRET`. `PORT` es opcional (predeterminado 8080); configurar 8081 si se usa la URL de Android incluida. `OUR_SOUR_DDL_AUTO` tiene valor por defecto `validate`: exige esquema ya creado compatible con las entidades. No inventar migraciones inexistentes ni usar `create-drop` en bases con datos. No se inicializan las cuentas/demo sin perfil demo. Las variables `EP3_DB_*` pertenecen al perfil demo; no confundirlas con `OUR_SOUR_DB_*` del perfil normal. Spring admite además sus overrides estándar `SPRING_DATASOURCE_*`, pero no son necesarios para este procedimiento.

### Pruebas backend

`./mvnw.cmd test` ejecuta las pruebas habilitadas por sus condiciones. Las de base real requieren `EP3_DB_TEST=true` y configuración demo válida; revisar reportes de Surefire y omisiones. Deben correr contra una instancia aislada de pruebas, nunca contra la grabación ni datos personales. No se incluye el runner histórico `docs/run_demo_tests.py` porque depende del workspace privado. No se trasladan resultados históricos ni logs como si fueran una ejecución de estos ZIP.

## Contenido y verificación

- Cada manifiesto JSON externo enumera **todos** los miembros del ZIP con ruta ordenada, origen lógico, tamaño y SHA-256, además de conteo total, archivos obligatorios y SHA-256 del ZIP. El manifiesto no se incluye dentro de su propio ZIP para evitar hash circular.
- `WHITELIST_FUENTES_*.json` fija los archivos individuales permitidos (sin captura indiscriminada de carpetas). Fuentes completas, recursos, pruebas, configuración de compilación y wrappers; documentos seleccionados: README/implementación originales y, en `docs/estudio/`, contrato API y mapa de código. Sus rutas históricas y enlaces externos pueden no existir en la extracción: son contexto, no instrucciones portables ni evidencia recién ejecutada.
- Excluidos: `.git`, `.gradle`, `.idea`, `.kotlin`, `.runtime`, `.env*`, `local.properties`, claves/certificados privados, `target`, `build`, APK/JAR compilados de aplicación, videos, capturas y logs. El JAR del wrapper Gradle es infraestructura de compilación necesaria, no salida compilada de la aplicación.
- El empaquetador y su prueba están en el workspace bajo `scripts/package_sources.py` y `scripts/test_package_sources.py`; no alteran código de producción, servicios, dispositivo, Git ni firma.
- Volver a abrir ambos ZIP y comparar cada hash/conteo con sus manifiestos; no tratar un nombre de archivo como prueba de integridad. Mantener juntos ZIP, manifiestos, whitelist y reporte de verificación. El reporte del workspace es `docs/PAQUETES_FUENTES_VERIFICADOS.md`.
