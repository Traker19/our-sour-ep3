# Contrato compartido EP3 (preservar endpoints existentes)

Backend raíz C:/Users/marcelo/Projects/our-sour-ep3/backend. Android C:/Users/marcelo/OneDrive/Escritorio/P. movil terminado/MyApplication. No cambiar versiones ni diseño. Dataset nuevo: exclusivamente ficticio, bebidas SIN ALCOHOL; pagos simulados.

Rutas existentes se conservan. Auth POST /api/auth/login {correo,password} → {token,tipo,id,nombre,correo,rol}; registro {nombre,correo,password}. GET /api/perfil protegido.

GET /api/ingredientes → lista {id,nombre,disponible,clasificacion,productoId}; clasificacion string (OUR_SOUR, FRUTA, JUGO, MIXER, OTRO). productoId Long nullable es asociación explícita; frontend no deduce por nombre. GET /api/productos → {id,nombre,descripcion,precio,stock,disponible,version}. PUT /api/productos/{id} exige la version recibida al consultar: si falta responde 400; si una compra, cancelación o edición ya cambió el producto responde 409 sin sobrescribir stock. Android conserva version en ProductDto al copiar el formulario. Precio de demo CLP entero entre 1 y 1000000000. GET /api/recetas → {id,nombre,descripcion,instrucciones,tiempoPreparacion,disponible} (mantener campos reales adicionales). GET /api/recetas/{id}/ingredientes existente: frontend leer contrato real del controlador.

POST /api/recomendaciones mantiene request real existente (leer controller, previsiblemente {ingredientes:[IDs]}). Mantener response actual {recetaId,nombreReceta,ingredientesTotales,ingredientesDisponibles,ingredientesFaltantes,porcentajeCoincidencia,faltantes:[nombres]}; extender con faltantesDetalle:[{ingredienteId,nombre,cantidad,unidad,productoId}] y dosificacion:[{ingredienteId,nombre,cantidad,unidad,productoId}], ambos listas. No romper campos actuales. Recomendación se ordena por porcentaje, recetas sin coincidencia se omiten como antes. Selección inválida se rechaza.

POST /api/recetas/{id}/consulta: autenticado, registra una consulta para ranking; 204 sin body.

POST /api/pedidos: preservar {productos:[{productoId,cantidad}]} y ampliar con direccion:string, metodoPago:string, pagoExitoso:boolean (en Android siempre explícitos). Si se conserva compatibilidad con clientes previos, documentar defaults seguros; para nuevas compras dirección obligatoria, pago solo SIMULADO y éxito explícito. Servidor calcula subtotal, costoDespacho (gratis desde 50000, de otro modo 3500), total y descuenta stock una vez en transacción. Respuesta conserva pedidoId,usuarioId,fecha,estado,total,detalles y añade subtotal,costoDespacho,direccion. Pago fallido no debe descontar ni crear pedido. GET /api/pedidos/mis-pedidos lista misma respuesta. No reintento automático de compra.

GET /api/admin/metricas (ADMIN) → {ingredientesMasSeleccionados:[{ingredienteId,nombre,selecciones}],combinacionesFrecuentes:[{ingredientes:string,busquedas:long}],recetasMasConsultadas:[{recetaId,nombre,consultas}],tendencias:[{fecha:string,busquedas:long}]}. POST recomendaciones registra un evento de búsqueda con IDs únicos ordenados, sin duplicar selección dentro de evento; validar antes de guardar; vistas separadas de búsquedas. Mantener GET /api/admin/estadisticas existente.

Android Room conserva catálogo/caché y selección frecuente por ID usuario. JWT almacenado protegido por Android Keystore sin contraseñas guardadas. 401 limpia sesión; mensajes 400/403/404/409/500 y red comprensibles. No demos de login locales como autoridad.

Cada implementador documenta discrepancias reales del contrato y archivos modificados en su informe; antes de cambiar un contrato avisa al padre. Tests RED→GREEN obligatorios para lógica nueva. No secretos ni credenciales privadas, no push/merge, no firma final.
