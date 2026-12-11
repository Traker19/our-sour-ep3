# OUR SOUR — Backend EP3

Spring Boot/Java académico con datos ficticios de bebidas SIN ALCOHOL y pagos exclusivamente simulados. Fuente de alcance: `Our Sour.pdf`. No usar esta demo para ventas, cobros ni datos personales reales.

## Requisitos y ejecución

Java 17, Maven Wrapper incluido, Docker Desktop activo. Versiones preservadas del proyecto original: Spring Boot 4.0.9, Java 17. No actualizar dependencias como solución automática.

Workspace Windows: `C:/Users/marcelo/Projects/our-sour-ep3`. Backend: subcarpeta `backend`. Android: `C:/Users/marcelo/OneDrive/Escritorio/P. movil terminado/MyApplication`.

```bash
python 'C:/Users/marcelo/Projects/our-sour-ep3/scripts/start_demo_mysql.py'
python 'C:/Users/marcelo/Projects/our-sour-ep3/scripts/run_demo_backend.py'
```

MySQL demo aislado en `127.0.0.1:13361/oursour_ep3_demo`, API loopback `http://127.0.0.1:8081`. El runner utiliza exclusivamente secretos generados de esta infraestructura en `.runtime`, no credenciales privadas del usuario. No compartir ese directorio. El perfil demo inicializa datos de prueba sin borrar los existentes ni reponer stock automáticamente. Detener servicios solo de forma controlada; no eliminar contenedores ni volúmenes como atajo.

Cuentas públicas y FICTICIAS de esta demo local:

- `demo.cliente@example.test` / `DemoCliente2026!`, rol CLIENTE.
- `demo.admin@example.test` / `DemoAdmin2026!`, rol ADMIN.

Nunca reutilizar esas claves para cuentas reales ni exponer la demo a internet.

## Arquitectura y contratos

Controller → Service → Repository JPA → MySQL, con DTO, Spring Security, BCrypt, JWT y autorización por roles. Contrato compartido completo: `../API_CONTRACT_EP3.md`.

| Función | Rutas principales |
|---|---|
| Estado | GET `/api/estado` |
| Registro/login/perfil | POST `/api/auth/registro`, POST `/api/auth/login`, GET `/api/perfil` |
| Catálogo | `/api/ingredientes`, `/api/productos`, `/api/recetas` |
| Motor | POST `/api/recomendaciones` con IDs únicos; porcentaje, dosificación y faltantes |
| Dosis | GET/POST `/api/recetas/{id}/ingredientes` |
| Vistas de receta | POST `/api/recetas/{id}/consulta` |
| Pedidos ficticios | POST `/api/pedidos`, GET `/api/pedidos/mis-pedidos`, GET `/api/pedidos/{id}` |
| Métricas ADMIN | GET `/api/admin/metricas`; estadísticas anteriores conservadas |

Los CRUD y cambios de estado administrativos exigen ADMIN. No confundir las guardias visuales de Android con autorización de API.

### Integridad de compras simuladas

POST de pedido exige productos/ID/cantidad, dirección ficticia, `metodoPago:"SIMULADO"` y `pagoExitoso:true` explícito. El servidor obtiene identidad desde JWT, precios desde MySQL y calcula subtotal, envío (3500 o gratis desde 50000), total y estado CONFIRMADO. Un pago simulado rechazado no crea pedido ni descuenta stock. Transacción y bloqueos protegen stock; cancelación repone una sola vez.

`productos.version` usa `@Version`: PUT administrativo debe reenviar la versión consultada. Ausencia → 400; formulario obsoleto → 409 sin restaurar stock ya comprado. Ver guía de reanudación para el fallo reproducido y su corrección. Precio CLP entero válido entre 1 y 1000000000; no se promete soporte de importes extremos de carrito Android.

### Recomendaciones y métricas

La selección se valida, deduplica y compara por IDs, no por nombres. Ingrediente→producto es una FK opcional explícita, útil para que Android agregue solo el producto faltante comprable. Se omiten recetas de coincidencia cero; porcentajes no verifican cantidades disponibles en casa. Las cantidades/unidades se entregan como dosificación.

Las búsquedas registran eventos distintos de las vistas de receta. Métricas: ingredientes seleccionados, combinaciones canónicas, recetas consultadas y búsquedas por fecha. No presentarlas como ventas ni usuarios únicos.

## Pruebas

```bash
python 'C:/Users/marcelo/Projects/our-sour-ep3/backend/docs/run_demo_tests.py' verificacion package
python 'C:/Users/marcelo/Projects/our-sour-ep3/scripts/verify_http_mysql.py'
```

El primer runner ejecuta pruebas y package contra la DB demo real; no usar Maven sin la configuración esperada y asumir que los tests de integración omitidos pasaron. El segundo requiere API arrancada, envía HTTP por socket, crea datos ficticios y lee MySQL para comprobar rechazo/pedido/stock/CRUD/métricas.

Resultados actuales: `../docs/VERIFIED_TEST_COUNTS.json`, `../docs/HTTP_MYSQL_RESULTS.json`, `../docs/REANUDACION_VERIFICADA.md`. Las evidencias antiguas de `docs/IMPLEMENTACION_EP3.md` son históricas; el documento de reanudación las actualiza sin ocultar fallos intermedios.

## Configuración y seguridad

El modo normal usa conexión externa y `ddl-auto=validate`; el modo demo usa esquema aislado con actualización aditiva. Variables: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `OUR_SOUR_JWT_SECRET` y perfil `demo` solo en la infraestructura ficticia. No introducir secretos en fuentes, JAR, capturas, logs de entrega ni Git.

No se usaron credenciales MySQL privadas ni se modificó el ZIP original. No se hicieron push/merge ni firma definitiva.

## Pendientes y defensa

Revisión independiente y aceptación visual admin, QR físico, Release firmado e instalado y video final requieren cierre. Dosis permite consulta/alta, no edición/borrado de relaciones. Guía de estudio y ejercicios en `../docs/GUIA_DEFENSA_Y_EJERCICIOS.md`; guion en `../docs/GUION_VIDEO_6M40.md`. La matriz identifica IMPLEMENTADO/PARCIAL/PENDIENTE/NO VERIFICADO por requisito.
