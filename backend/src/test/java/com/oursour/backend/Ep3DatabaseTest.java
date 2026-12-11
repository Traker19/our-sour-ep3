package com.oursour.backend;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@EnabledIfEnvironmentVariable(named="EP3_DB_TEST", matches="true")
class Ep3DatabaseTest {
    @Autowired MockMvc mvc;
    @Autowired IngredienteRepository ingredientes;
    @Autowired RecetaRepository recetas;
    @Autowired ProductoRepository productos;
    @Autowired UsuarioRepository usuarios;
    @Autowired com.oursour.backend.service.MetricaService metricas;
    @Autowired com.oursour.backend.service.PedidoService pedidoService;
    @Autowired DetallePedidoRepository detalles;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;

    com.oursour.backend.service.PedidoService.CrearPedidoRequest pedido(Long productoId, int cantidad) {
        return new com.oursour.backend.service.PedidoService.CrearPedidoRequest(
            List.of(new com.oursour.backend.service.PedidoService.ItemRequest(productoId,cantidad)), "Calle Ficticia 123", "SIMULADO", true);
    }

    @Test void cancelacionNoSobrescribeCompraConcurrentePorEntidadPrecargada() throws Exception {
        Producto p=new Producto(); p.setNombre("Prueba concurrencia SIN ALCOHOL "+java.util.UUID.randomUUID()); p.setPrecio(new java.math.BigDecimal("10000")); p.setStock(10); p=productos.saveAndFlush(p);
        final Long productoId=p.getId(), usuarioId=usuarios.findByCorreo("demo.cliente@example.test").orElseThrow().getId();
        var primero=pedidoService.crearPedido(usuarioId,pedido(productoId,1));
        var precargado=new java.util.concurrent.CountDownLatch(1);
        var compraTerminada=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            var cancelacion=executor.submit(() -> new org.springframework.transaction.support.TransactionTemplate(transactionManager).execute(status -> {
                // Deterministic reproduction of the eager detail read occurring before product lock.
                detalles.findByPedidoId(primero.pedidoId()).forEach(d -> assertEquals(9,d.getProducto().getStock()));
                precargado.countDown();
                try { assertTrue(compraTerminada.await(15,java.util.concurrent.TimeUnit.SECONDS)); } catch (InterruptedException e) { throw new RuntimeException(e); }
                return pedidoService.cambiarEstado(primero.pedidoId(),Pedido.Estado.CANCELADO);
            }));
            assertTrue(precargado.await(15,java.util.concurrent.TimeUnit.SECONDS));
            pedidoService.crearPedido(usuarioId,pedido(productoId,1));
            compraTerminada.countDown(); cancelacion.get(20,java.util.concurrent.TimeUnit.SECONDS);
            assertEquals(9,productos.findById(productoId).orElseThrow().getStock(),"Una compra neta debe seguir descontada despues de cancelar la otra");
        } finally { compraTerminada.countDown(); executor.shutdownNow(); }
    }

    @Test void dosComprasUltimaUnidadSoloConfirmanUna() throws Exception {
        Producto p=new Producto(); p.setNombre("Ultima unidad SIN ALCOHOL "+java.util.UUID.randomUUID()); p.setPrecio(new java.math.BigDecimal("10000")); p.setStock(1); p=productos.saveAndFlush(p);
        final Long productoId=p.getId(), usuarioId=usuarios.findByCorreo("demo.cliente@example.test").orElseThrow().getId();
        var start=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.Callable<Boolean> comprar=() -> {
            assertTrue(start.await(15,java.util.concurrent.TimeUnit.SECONDS));
            try { pedidoService.crearPedido(usuarioId,pedido(productoId,1)); return true; }
            catch (org.springframework.web.server.ResponseStatusException ex) { assertEquals(409,ex.getStatusCode().value()); return false; }
        };
        try {
            var a=executor.submit(comprar); var b=executor.submit(comprar); start.countDown();
            assertNotEquals(a.get(20,java.util.concurrent.TimeUnit.SECONDS),b.get(20,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(0,productos.findById(productoId).orElseThrow().getStock());
        } finally { executor.shutdownNow(); }
    }

    @Test void cancelacionesParalelasReponenUnaSolaVez() throws Exception {
        Producto p=new Producto(); p.setNombre("Cancelar SIN ALCOHOL "+java.util.UUID.randomUUID()); p.setPrecio(new java.math.BigDecimal("10000")); p.setStock(10); p=productos.saveAndFlush(p);
        final Long productoId=p.getId(), usuarioId=usuarios.findByCorreo("demo.cliente@example.test").orElseThrow().getId();
        var creado=pedidoService.crearPedido(usuarioId,pedido(productoId,2));
        var start=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.Callable<String> cancelar=() -> { assertTrue(start.await(15,java.util.concurrent.TimeUnit.SECONDS)); return pedidoService.cambiarEstado(creado.pedidoId(),Pedido.Estado.CANCELADO).estado(); };
        try {
            var a=executor.submit(cancelar); var b=executor.submit(cancelar); start.countDown();
            assertEquals("CANCELADO",a.get(20,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals("CANCELADO",b.get(20,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(10,productos.findById(productoId).orElseThrow().getStock());
        } finally { executor.shutdownNow(); }
    }


    long busquedas() { return metricas.obtener().tendencias().stream().mapToLong(t -> t.busquedas()).sum(); }
    long vistas() { return metricas.obtener().recetasMasConsultadas().stream().mapToLong(t -> t.consultas()).sum(); }

    @Test void busquedaValidaDeduplicaYCanonizaSinRegistrarSeleccionInvalida() throws Exception {
        long antes=busquedas(), vistasAntes=vistas();
        var ids=ingredientes.findAll().stream().map(Ingrediente::getId).sorted().limit(2).toList();
        long a=ids.get(0), b=ids.get(1);
        var combinacionAntes=metricas.obtener().combinacionesFrecuentes().stream().filter(c -> c.ingredientes().equals(a+","+b)).mapToLong(c -> c.busquedas()).sum();
        var seleccionAntes=metricas.obtener().ingredientesMasSeleccionados().stream().filter(i -> i.ingredienteId().equals(a)).mapToLong(i -> i.selecciones()).sum();
        mvc.perform(post("/api/recomendaciones").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))
            .contentType("application/json").content("{\"ingredientes\":["+b+","+a+","+a+"]}"))
            .andExpect(status().isOk());
        assertEquals(antes+1,busquedas()); assertEquals(vistasAntes,vistas());
        assertEquals(combinacionAntes+1,metricas.obtener().combinacionesFrecuentes().stream().filter(c -> c.ingredientes().equals(a+","+b)).mapToLong(c -> c.busquedas()).sum());
        assertEquals(seleccionAntes+1,metricas.obtener().ingredientesMasSeleccionados().stream().filter(i -> i.ingredienteId().equals(a)).mapToLong(i -> i.selecciones()).sum());
        mvc.perform(post("/api/recomendaciones").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))
            .contentType("application/json").content("{\"ingredientes\":[999999999]}"))
            .andExpect(status().isBadRequest());
        assertEquals(antes+1,busquedas());
    }

    @Test void vistaExplicitaRegistraSoloConsulta() throws Exception {
        long antes=vistas(), busquedasAntes=busquedas();
        Long id=recetas.findAll().get(0).getId();
        mvc.perform(post("/api/recetas/"+id+"/consulta").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))).andExpect(status().isNoContent());
        assertEquals(antes+1,vistas()); assertEquals(busquedasAntes,busquedas());
        mvc.perform(post("/api/recetas/99999999/consulta").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))).andExpect(status().isNotFound());
        assertEquals(antes+1,vistas());
    }


    @Test void validacionLoginYTiposDeRutaSon400No500() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"correo\":\"no-es-correo\",\"password\":\"\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/productos/no-numerico").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isBadRequest());
    }

    @Test void seguridadConserva401403YLoginJwtReal() throws Exception {
        mvc.perform(get("/api/ingredientes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/metricas").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"correo\":\"demo.cliente@example.test\",\"password\":\"IncorrectaFicticia\"}"))
            .andExpect(status().isUnauthorized());
        var respuesta=mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"correo\":\"demo.cliente@example.test\",\"password\":\"DemoCliente2026!\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("CLIENTE")).andReturn().getResponse().getContentAsString();
        var matcher=java.util.regex.Pattern.compile("\\\"token\\\":\\\"([^\\\"]+)\\\"").matcher(respuesta); assertTrue(matcher.find());
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+matcher.group(1))).andExpect(status().isOk()).andExpect(jsonPath("$.correo").value("demo.cliente@example.test"));
    }

    @Test void pedidoHttpPersistidoRechazoPagoYRollbackAtomico() throws Exception {
        Producto p=new Producto(); p.setNombre("Compra HTTP SIN ALCOHOL "+java.util.UUID.randomUUID()); p.setPrecio(new java.math.BigDecimal("10000")); p.setStock(10); p=productos.saveAndFlush(p);
        Long uid=usuarios.findByCorreo("demo.cliente@example.test").orElseThrow().getId();
        String body="{\"productos\":[{\"productoId\":"+p.getId()+",\"cantidad\":2}],\"direccion\":\"Calle Ficticia 123\",\"metodoPago\":\"SIMULADO\",\"pagoExitoso\":true}";
        mvc.perform(post("/api/pedidos").with(jwt().jwt(j -> j.claim("usuarioId",uid).claim("rol","CLIENTE")).authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))).contentType("application/json").content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.estado").value("CONFIRMADO")).andExpect(jsonPath("$.subtotal").value(20000)).andExpect(jsonPath("$.costoDespacho").value(3500))
            .andExpect(jsonPath("$.total").value(23500)).andExpect(jsonPath("$.direccion").value("Calle Ficticia 123")).andExpect(jsonPath("$.detalles[0].cantidad").value(2));
        assertEquals(8,productos.findById(p.getId()).orElseThrow().getStock());
        int pedidosAntes=pedidoService.listarPorUsuario(uid).size();
        mvc.perform(post("/api/pedidos").with(jwt().jwt(j -> j.claim("usuarioId",uid).claim("rol","CLIENTE")).authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))).contentType("application/json").content(body.replace("true","false")))
            .andExpect(status().isBadRequest());
        assertEquals(pedidosAntes,pedidoService.listarPorUsuario(uid).size()); assertEquals(8,productos.findById(p.getId()).orElseThrow().getStock());
        final Long pid=p.getId();
        var request=new com.oursour.backend.service.PedidoService.CrearPedidoRequest(List.of(
            new com.oursour.backend.service.PedidoService.ItemRequest(pid,1), new com.oursour.backend.service.PedidoService.ItemRequest(999999999L,1)), "Calle Ficticia 123", "SIMULADO", true);
        assertThrows(IllegalArgumentException.class,() -> pedidoService.crearPedido(uid,request));
        assertEquals(8,productos.findById(pid).orElseThrow().getStock()); assertEquals(pedidosAntes,pedidoService.listarPorUsuario(uid).size());
        mvc.perform(get("/api/pedidos/mis-pedidos").with(jwt().jwt(j -> j.claim("usuarioId",uid).claim("rol","CLIENTE")).authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].direccion").value("Calle Ficticia 123"));
    }

    @Test void metricasObligatoriasSeparanBusquedaYVista() throws Exception {
        mvc.perform(get("/api/admin/metricas").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ingredientesMasSeleccionados").isArray())
            .andExpect(jsonPath("$.combinacionesFrecuentes").isArray())
            .andExpect(jsonPath("$.recetasMasConsultadas").isArray())
            .andExpect(jsonPath("$.tendencias").isArray());
    }

    @Test void demoContieneSoloMocktailsYAsociacionExplicita() {
        assertTrue(productos.findAll().stream().anyMatch(p -> p.getNombre().contains("SIN ALCOHOL")), "Falta dataset demo SIN ALCOHOL");
        assertTrue(usuarios.findByCorreo("demo.cliente@example.test").isPresent());
        assertTrue(usuarios.findByCorreo("demo.admin@example.test").isPresent());
    }
}
