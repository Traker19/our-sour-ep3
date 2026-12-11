package com.oursour.backend;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import com.oursour.backend.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@EnabledIfEnvironmentVariable(named="EP3_DB_TEST", matches="true")
class ProductoRevisionTest {
    @Autowired MockMvc mvc;
    @Autowired ProductoRepository productos;
    @Autowired UsuarioRepository usuarios;
    @Autowired PedidoService pedidos;
    @Autowired ProductoService servicio;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;

    Producto producto(String precio) {
        Producto p=new Producto(); p.setNombre("Revision SIN ALCOHOL "+UUID.randomUUID());
        p.setPrecio(new BigDecimal(precio)); p.setStock(10); return p;
    }
    String body(Producto p, String version) {
        return "{\"nombre\":\""+p.getNombre()+"\",\"precio\":"+p.getPrecio()+",\"stock\":10"+version+"}";
    }
    PedidoService.CrearPedidoRequest pedido(Long id) {
        return new PedidoService.CrearPedidoRequest(List.of(new PedidoService.ItemRequest(id,1)),"Calle Ficticia 123","SIMULADO",true);
    }
    Long uid() { return usuarios.findByCorreo("demo.cliente@example.test").orElseThrow().getId(); }

    @Test void parametroBusquedaAusenteEs400() throws Exception {
        mvc.perform(get("/api/productos/buscar")
            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isBadRequest());
    }

    @Test void putSinVersionEs400SinEfectos() throws Exception {
        Producto p=productos.saveAndFlush(producto("10000"));
        mvc.perform(put("/api/productos/"+p.getId()).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
            .contentType("application/json").content(body(p,""))).andExpect(status().isBadRequest());
        assertEquals(10,productos.findById(p.getId()).orElseThrow().getStock());
    }

    @Test void putObsoletoTrasCompraOCancelacionEs409() throws Exception {
        Producto p=productos.saveAndFlush(producto("10000"));
        var creado=pedidos.crearPedido(uid(),pedido(p.getId()));
        mvc.perform(put("/api/productos/"+p.getId()).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
            .contentType("application/json").content(body(p,",\"version\":0"))).andExpect(status().isConflict());
        assertEquals(9,productos.findById(p.getId()).orElseThrow().getStock());
        pedidos.cambiarEstado(creado.pedidoId(),Pedido.Estado.CANCELADO);
        mvc.perform(put("/api/productos/"+p.getId()).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
            .contentType("application/json").content(body(p,",\"version\":1"))).andExpect(status().isConflict());
        assertEquals(10,productos.findById(p.getId()).orElseThrow().getStock());
    }

    @Test void putConcurrenteNoUsaEntidadPrecargadaAntesDeCompra() throws Exception {
        Producto p=productos.saveAndFlush(producto("10000"));
        Long id=p.getId(), usuario=uid();
        var precargado=new java.util.concurrent.CountDownLatch(1);
        var compraTerminada=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            var actualizacion=executor.submit(() -> new org.springframework.transaction.support.TransactionTemplate(transactionManager).execute(status -> {
                assertEquals(10,productos.findById(id).orElseThrow().getStock());
                precargado.countDown();
                try {
                    assertTrue(compraTerminada.await(15,java.util.concurrent.TimeUnit.SECONDS));
                    mvc.perform(put("/api/productos/"+id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType("application/json").content(body(p,",\"version\":0"))).andExpect(status().isConflict());
                } catch (Exception e) { throw new RuntimeException(e); }
                // MockMvc shares this synthetic outer transaction. The expected
                // service conflict marks it rollback-only; do not try to commit it.
                status.setRollbackOnly();
                return null;
            }));
            assertTrue(precargado.await(15,java.util.concurrent.TimeUnit.SECONDS));
            pedidos.crearPedido(usuario,pedido(id)); compraTerminada.countDown();
            actualizacion.get(20,java.util.concurrent.TimeUnit.SECONDS);
            assertEquals(9,productos.findById(id).orElseThrow().getStock());
        } finally { compraTerminada.countDown(); executor.shutdownNow(); }
    }

    @Test void compraRechazaPrecioFraccionalPreexistenteSinDescontar() throws Exception {
        Producto p=productos.saveAndFlush(producto("123.50"));
        Long id=p.getId(), usuario=uid();
        int antes=pedidos.listarPorUsuario(usuario).size();
        assertThrows(IllegalArgumentException.class, () -> pedidos.crearPedido(usuario,pedido(id)));
        assertEquals(10,productos.findById(id).orElseThrow().getStock());
        assertEquals(antes,pedidos.listarPorUsuario(usuario).size());
    }

    @Test void precioClpFraccionalOFueraDeRangoEs400SinPersistir() throws Exception {
        for (String precio:List.of("123.50","1000000001","0","-1")) {
            Producto p=producto(precio);
            mvc.perform(post("/api/productos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .contentType("application/json").content(body(p,""))).andExpect(status().isBadRequest());
            assertFalse(productos.existsByNombreIgnoreCase(p.getNombre()));
        }
    }
}
