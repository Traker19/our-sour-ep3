# Implementación local EP3 — backend

## Alcance y estado

Implementado únicamente en `backend`, rama local `feature/integracion-backend-ep3`. No hay commits, staging, push, cambios de versiones, cambios Android ni modificación de la infraestructura del padre. La copia local de `application.properties` se saneó: sus valores privados se sustituyeron por variables externas para evitar incluirlos en el JAR. El proyecto original fuera de este workspace no se modificó.

**Verificación final:** `python docs/run_demo_tests.py final-package package` terminó con código 0: **23 pruebas, 0 fallos, 0 errores, 0 omitidas**, contra MySQL 8.4.13 del contenedor aislado en `127.0.0.1:13361/oursour_ep3_demo`. Se generó `target/oursour-backend-0.0.1-SNAPSHOT.jar`. Se inspeccionó el recurso `application.properties` dentro del JAR: conexión externalizada; búsqueda de los secretos generados de infraestructura en las entradas del JAR: ninguno encontrado. SHA-256 y comprobaciones en el JSON de evidencia. Las peticiones se verificaron con MockMvc, filtros de seguridad y persistencia MySQL reales; no se inició un servidor HTTP/Tomcat por este agente. La prueba por socket HTTP queda al padre.

## Fases implementadas

1. **Ingredientes y recomendaciones:** clasificación explícita `OUR_SOUR`, `FRUTA`, `JUGO`, `MIXER`, `OTRO`; `productoId` nullable con FK y validación del producto asociado en creación/actualización. Default de clasificación `OTRO` para clientes existentes. No se infiere asociación por nombre. Selecciones vacías, IDs nulos/no positivos/inexistentes/no disponibles se rechazan antes de registrar eventos. IDs duplicados cuentan una sola vez. Máximo 200 IDs de entrada.
2. **Dosificación y faltantes:** se preservan los campos anteriores del motor y se agregan `dosificacion` y `faltantesDetalle` con IDs, cantidades, unidades y asociación de producto. Se conserva coincidencia porcentual, orden descendente y omisión de recetas con cero coincidencias.
3. **Pedido simulado:** dirección persistida, pago exclusivamente `SIMULADO` con éxito explícito, subtotal calculado en servidor, despacho 3500 bajo 50000 y gratis desde 50000 inclusive. Pago rechazado no crea pedido, no consulta ni descuenta stock. Compra, detalles y descuento son una transacción. Se conservan historial y estados anteriores.
4. **Concurrencia y errores:** productos bloqueados en orden ascendente; cancelación bloquea primero el pedido, luego sus productos; repetir el mismo estado es idempotente. Stock insuficiente, producto no disponible y transición imposible responden 409. Se conservaron 401/403/404 y se corrigieron validaciones/formato de ruta que anteriormente llegaban a 500.
5. **Métricas y demo:** eventos persistidos de búsqueda y de consulta separados; agregados de ingredientes seleccionados, combinación canónica, recetas consultadas y búsquedas por fecha. Perfil demo aislado, datos ficticios exclusivamente SIN ALCOHOL y sin pasarela real.

### Hallazgo importante de concurrencia

La primera prueba determinista reprodujo una pérdida de stock: después de dos compras y una cancelación, se esperaba 9 y se obtenía 10. Una entidad `Producto` precargada por un detalle EAGER quedaba obsoleta en la caché de primer nivel, aunque luego se ejecutara una consulta con bloqueo.

Se comprobó además que `EntityManager.refresh(..., PESSIMISTIC_WRITE)` con esta combinación Hibernate/MySQL emitía un SELECT adicional sin bloqueo y podía recuperar el snapshot anterior de `REPEATABLE_READ`: esa primera solución falló y hasta permitió dos compras de la última unidad. No se conservó esa solución. La implementación final mantiene el bloqueo, hace `detach` de la entidad precargada y vuelve a hidratarla mediante una **consulta bloqueante de lectura actual**; se aplica también al pedido para evitar un estado obsoleto. Pasan las pruebas de última unidad, doble cancelación y compra concurrente con cancelación. No hay reintento automático de compras.

## Contrato efectivo (compatible por extensión)

El documento compartido `../API_CONTRACT_EP3.md` no se modificó. No se detectaron discrepancias de nombres de campos con él. Cambio operativo deliberado: la configuración local ya no contiene credenciales privadas; cualquier arranque requiere entorno externo y el perfil demo usa su base aislada.

| Ruta | Contrato / seguridad |
|---|---|
| `POST /api/auth/login` | `{correo,password}`; respuesta existente `{token,tipo,id,nombre,correo,rol,mensaje}`; JWT real, BCrypt |
| `GET /api/ingredientes` | Respuesta existente más `clasificacion` y `productoId`; autenticado |
| `GET /api/productos` | Respuesta anterior intacta; autenticado |
| `GET /api/recetas` y `/{id}` | Campos anteriores intactos; autenticado |
| `GET /api/recetas/{id}/ingredientes` | Se conserva forma real: lista `{id,receta:{...},ingrediente:{id,nombre,descripcion,disponible,clasificacion,productoId},cantidad,unidadMedida}`. **Aquí es `unidadMedida`, no `unidad`.** |
| `POST /api/recomendaciones` | `{ingredientes:[IDs]}`; respuesta anterior más listas `dosificacion` y `faltantesDetalle`, ambas `{ingredienteId,nombre,cantidad,unidad,productoId}`; autenticado |
| `POST /api/recetas/{id}/consulta` | Sin cuerpo; autenticado CLIENTE/ADMIN; 204; 404 si no existe |
| `POST /api/pedidos` | `{productos:[{productoId,cantidad}],direccion,metodoPago:"SIMULADO",pagoExitoso:true}`; 201; usuario del JWT |
| `GET /api/pedidos/mis-pedidos` | Respuesta anterior más `subtotal,costoDespacho,direccion` en cada pedido |
| `GET /api/pedidos/{id}` | Propietario o ADMIN; 403 para otro cliente |
| `PUT /api/pedidos/{id}/estado` | Contrato anterior `{estado}`; solo ADMIN; cancelación repone una vez |
| `GET /api/admin/metricas` | Solo ADMIN; campos exactos del contrato compartido |
| `GET /api/admin/estadisticas` | Sin cambios |

**Compatibilidad de compras antiguas:** la forma de `productos` se conserva, pero omitir dirección, método de pago o éxito explícito produce **400**, sin crear pedido. No se inventa una dirección ni se supone que un pago fue exitoso. Se conserva un constructor Java de un argumento que utiliza nulos precisamente para fallar de forma segura. Esto implementa la alternativa segura prevista por el contrato; Android debe enviar los campos nuevos explícitamente.

**Métricas:** `combinacionesFrecuentes[].ingredientes` contiene IDs únicos ordenados separados por coma (ej. `1,2`), no nombres inferidos. Una búsqueda válida cuenta incluso si retorna cero recetas. Cada ingrediente suma como máximo una selección por evento. Las consultas solo se registran mediante el POST explícito; GET de receta y búsqueda no incrementan vistas. `tendencias[].fecha` es `yyyy-MM-dd` en la fecha local de la JVM; no representa ventas. Los rankings usan conteo descendente e ID/combinación ascendente para desempate.

**Errores:** se preservan cuerpos locales existentes `{error:...}`; el advice general devuelve `{fecha,estado,error,mensaje,ruta}`. El consumidor debe admitir ambos formatos. 400 datos inválidos/pago simulado rechazado; 401 ausencia/fracaso de autenticación; 403 rol/propiedad; 404 recurso faltante; 409 stock/estado/concurrencia/integridad; 500 mensaje genérico sin secretos.

## Perfil demo y credenciales ficticias

Activar `SPRING_PROFILES_ACTIVE=demo`. El perfil escucha por defecto en loopback, usa únicamente el schema de demo y exige contraseña de DB externa. La clave JWT sigue siendo `OUR_SOUR_JWT_SECRET` externa. Variables admitidas (fuera de demo se requieren `OUR_SOUR_DB_URL`, `OUR_SOUR_DB_USER`, `OUR_SOUR_DB_PASSWORD`, o las propiedades `SPRING_DATASOURCE_*`; el modo normal usa `ddl-auto=validate`):

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (precedencia de Spring), o `EP3_DB_URL`, `EP3_DB_USER`, `EP3_DB_PASSWORD`.
- URL local por defecto: `jdbc:mysql://127.0.0.1:13361/oursour_ep3_demo?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC`.
- La inicialización comprueba `connection.getCatalog()` antes de insertar y rechaza otro schema. No ejecutar nunca este perfil contra bases privadas; Hibernate realiza `ddl-auto=update` durante el arranque antes del inicializador.

Usuarios públicos ficticios para esta demo local, **no credenciales personales**:

| Rol | Correo | Contraseña ficticia |
|---|---|---|
| CLIENTE | `demo.cliente@example.test` | `DemoCliente2026!` |
| ADMIN | `demo.admin@example.test` | `DemoAdmin2026!` |

El seed agrega tres productos SIN ALCOHOL (base cítrica, jugo de frutos y granadina), seis ingredientes clasificados y tres recetas de mocktails con cantidades e instrucciones. Stock inicial 100 en cada producto semilla. Es idempotente: no restablece inventario ni borra pedidos al reiniciar. Si ya existe catálogo no lo reemplaza. Las pruebas de integración también dejan productos y pedidos sintéticos con nombres `... SIN ALCOHOL <UUID>`; no son ventas reales. Los tres productos semilla siguen identificables por sus nombres sin UUID; no asumir cantidades actuales sin consultar.

Los secretos de infraestructura se leen de `../.runtime/demo-state.json` únicamente en el runner local, se transmiten por entorno y se redactan en su salida. No están incorporados a archivos fuente, al JAR ni a Git. No se modificó dicho archivo.

## Pruebas y comandos reales

Desde `backend` en Git Bash:

```bash
export JAVA_HOME='C:/Users/marcelo/AppData/Local/Programs/Eclipse Adoptium/jdk-17.0.19.10-hotspot'
export TMPDIR='C:/Users/marcelo/AppData/Local/hermes/cache/scratch'
unset MSYS_NO_PATHCONV
export MSYS2_ARG_CONV_EXCL=''
./mvnw -q package
# Resultado real: exit 0; 23 declaradas, 12 ejecutadas, 11 omitidas por guard de DB.

python docs/run_demo_tests.py final-package package
# Resultado real: exit 0; 23 ejecutadas, 0 fallos, 0 errores, 0 omitidas.
```

El runner usa `mvnw.cmd` mediante `cmd.exe` en Windows: `bash` desde Python resolvía WSL sin `/bin/bash`, y lanzar el ejecutable de bash empacado en WindowsApps produjo acceso denegado. Esos bloqueos se resolvieron sin cambiar herramientas ni versiones. El runner levanta únicamente contexto de pruebas, no servidor HTTP. Ambas clases de integración requieren `EP3_DB_TEST=true` y perfil demo; una ejecución Maven normal no toca bases privadas.

| Evidencia RED | Falla observada | GREEN posterior |
|---|---|---|
| `ep3-backend-red1.log` | 1 fallo: selección inexistente aceptada | `green1`: exit 0 |
| `ep3-backend-red2.log` | 1 error: método de clasificación aún inexistente (contrato nuevo) | `green2`: exit 0 |
| `ep3-backend-red3.log` | 3 fallos: faltaban contrato de pago/despacho y validación temprana | `green3`: exit 0 |
| `ep3-backend-red4.log` | 2 fallos: stock respondía excepción incorrecta y faltaba bloqueo del pedido | `green4`: exit 0 |
| `ep3-backend-red5.log` | 2 fallos con MySQL: no había seed y métricas respondían 404 | `green5`: exit 0 |
| `ep3-backend-red6.log` | 4 fallos: no se registraban búsqueda/vista y asociación/clasificación no se validaban/actualizaban | `green6`: exit 0 |
| `ep3-backend-red7.log` | 1 fallo: cancelación perdía una compra concurrente (esperado 9, real 10) | primer `green7` falló; SQL en `debug7`; `green7b` exit 0 con detach + lectura bloqueante actual |
| `ep3-backend-red8.log` | 1 fallo: validación de login respondía 500 en lugar de 400 | `green8`: exit 0 |
| `ep3-backend-final-package.log` | Verificación final íntegra | 23/23, exit 0 |

Logs originales en el scratch autorizado; copia local de evidencia en `docs/evidencias/` (logs ignorados por Git). Resumen programático y nombres de casos en `docs/evidencias/RESULTADOS_PRUEBAS.json`. Surefire original en `target/surefire-reports`.

Distribución final: `RecomendacionEp3Test` 4; `IngredienteEp3Test` 2; `PedidoEp3Test` 6; `Ep3DatabaseTest` 10; `OursourBackendApplicationTests` 1. Se verificaron además login JWT real, roles 401/403, pedido HTTP MockMvc + detalles persistidos, historial, pago fallido sin efectos, rollback si falla el segundo producto, búsquedas canónicas, vistas separadas, última unidad concurrente y doble cancelación. Queda el aviso benigno de OpenJDK sobre class-data sharing por Mockito; no son fallos de prueba.

## Archivos cambiados

Modificados respecto de la copia recibida:
- `.gitignore` (protege secretos locales y archivos generados).
- `src/main/resources/application.properties` (conexión externa obligatoria, sin credenciales privadas y sin actualización de schema por defecto).
- `src/main/java/com/oursour/backend/model/{Ingrediente,Pedido}.java`.
- `src/main/java/com/oursour/backend/service/{IngredienteService,RecomendacionService,PedidoService}.java`.
- `src/main/java/com/oursour/backend/repository/PedidoRepository.java`.
- `src/main/java/com/oursour/backend/exception/GlobalExceptionHandler.java`.
- `src/test/java/com/oursour/backend/OursourBackendApplicationTests.java` (opt-in DB demo).

Nuevos:
- `config/DemoDataInitializer.java`, `model/EventoMetrica.java`, `repository/EventoMetricaRepository.java`, `service/MetricaService.java`, `controller/{MetricaController,ConsultaRecetaController}.java`, bajo el paquete principal.
- `src/main/resources/application-demo.properties`.
- `src/test/java/com/oursour/backend/{RecomendacionEp3Test,IngredienteEp3Test,PedidoEp3Test,Ep3DatabaseTest}.java`.
- Este documento, `docs/run_demo_tests.py` y evidencia local generada.

Modelo relacional añadido: `ingredientes.clasificacion`, FK nullable `ingredientes.producto_id → productos.id`; `pedidos.subtotal`, `pedidos.costo_despacho`, `pedidos.direccion`; tabla `eventos_metricas` con tipo, fecha, combinación o FK a receta e índice tipo/fecha. No se cambió el esquema privado ni se ejecutaron migraciones sobre él.

## Preguntas de defensa

- **¿Quién calcula el total y valida stock?** El backend. Android nunca autoriza cantidades ni importes por sí solo.
- **¿Por qué productoId y no buscar nombres?** La FK identifica una asociación única aunque cambien nombres o haya ingredientes parecidos.
- **¿Cómo se calcula coincidencia?** Ingredientes seleccionados únicos presentes / ingredientes de la receta, redondeado a dos decimales; cero coincidencias se omite.
- **¿Una búsqueda es una consulta de receta?** No: son eventos diferentes y pruebas verifican que incrementar uno no altera el otro.
- **¿Qué ocurre si falla el pago?** Es solo simulación; el servidor rechaza antes de crear el pedido y descontar stock. No hay cobro ni datos bancarios.
- **¿Qué evita vender dos veces la última unidad?** Transacción y bloqueo pesimista con lectura actual; lo comprueban dos llamadas paralelas sobre MySQL real.
- **¿Por qué bloquear también el pedido al cancelar?** Para que dos cancelaciones no repongan dos veces. Los productos por sí solos no protegen el estado del pedido.
- **¿Por qué no bastó refresh?** En esta versión produjo SELECT de snapshot. El test falló y el SQL lo evidenció; detach más consulta bloqueante actual pasa el caso.
- **¿Qué falta para producción?** Migraciones versionadas, métricas agregadas en SQL/paginadas, observabilidad, configuración y secretos de producción, políticas de retención y una revisión de seguridad completa. Nada de eso se afirma validado aquí.

## Pendientes y límites

- El padre debe arrancar el JAR con entorno demo y probar HTTP por socket, además de integrar Android/dispositivo. Este agente no inició servidor ni modificó Android.
- No se cambió el contrato compartido; distinguir `unidadMedida` del endpoint relacional y `unidad` en dosificación.
- Los agregados de métricas leen todos los eventos en memoria: suficiente para esta demo, no solución de escala. La zona de tendencias es la local de JVM.
- No se garantiza idempotencia entre dos POST de compra independientes: no hay clave de idempotencia. Android no debe reintentar automáticamente un POST de compra con resultado incierto.
- La inicialización no restablece fixtures ni datos. No se borraron bases, volúmenes ni registros previos para fabricar un resultado limpio.
- No hay commits base en este repositorio nuevo: `git diff` vacío no representa ausencia de cambios; las fuentes aparecen no rastreadas. No se hizo `git add .` ni ningún staging.
