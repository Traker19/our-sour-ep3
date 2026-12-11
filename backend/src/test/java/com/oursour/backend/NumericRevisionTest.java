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
class NumericRevisionTest {
    @Autowired MockMvc mvc;
    @Autowired ProductoRepository productos;
    @Autowired UsuarioRepository usuarios;
    @Autowired PedidoService pedidos;

    Producto producto(String precio, int stock) {
        Producto p = new Producto();
        p.setNombre("Limite ficticio SIN ALCOHOL " + UUID.randomUUID());
        p.setPrecio(new BigDecimal(precio)); p.setStock(stock);
        return productos.saveAndFlush(p);
    }
    Long uid() { return usuarios.findByCorreo("demo.cliente@example.test").orElseThrow().getId(); }
    PedidoService.CrearPedidoRequest solicitud(Producto... ps) {
        return new PedidoService.CrearPedidoRequest(java.util.Arrays.stream(ps)
            .map(p -> new PedidoService.ItemRequest(p.getId(), 1)).toList(),
            "Calle Ficticia 123", "SIMULADO", true);
    }
    void reponerAlMaximo(Producto p) {
        Producto actual = productos.findById(p.getId()).orElseThrow();
        actual.setStock(Integer.MAX_VALUE); productos.saveAndFlush(actual);
    }
    void cancelarEs409(Long id) throws Exception {
        mvc.perform(put("/api/pedidos/" + id + "/estado")
            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
            .contentType("application/json").content("{\"estado\":\"CANCELADO\"}"))
            .andExpect(status().isConflict());
    }
    @Test void cancelacionMultilineaRevierteReposicionAnterior() throws Exception {
        Producto primero = producto("1000", 2), ultimo = producto("1000", 2);
        var pedido = pedidos.crearPedido(uid(), solicitud(primero, ultimo));
        reponerAlMaximo(ultimo);
        Long version = productos.findById(primero.getId()).orElseThrow().getVersion();
        cancelarEs409(pedido.pedidoId());
        assertEquals(1, productos.findById(primero.getId()).orElseThrow().getStock());
        assertEquals(version, productos.findById(primero.getId()).orElseThrow().getVersion());
        assertEquals(Integer.MAX_VALUE, productos.findById(ultimo.getId()).orElseThrow().getStock());
        assertEquals("CONFIRMADO", pedidos.buscarPorId(pedido.pedidoId()).estado());
    }
    String json(List<PedidoService.ItemRequest> items) {
        return "{\"productos\":[" + items.stream().map(i -> "{\"productoId\":" + i.productoId()
            + ",\"cantidad\":" + i.cantidad() + "}").collect(java.util.stream.Collectors.joining(","))
            + "],\"direccion\":\"Calle Ficticia 123\",\"metodoPago\":\"SIMULADO\",\"pagoExitoso\":true}";
    }
    void compraEs400SinEfectos(List<PedidoService.ItemRequest> items) throws Exception {
        int antes = pedidos.listarPorUsuario(uid()).size();
        var snapshots = items.stream().map(i -> productos.findById(i.productoId()).orElseThrow()).toList();
        mvc.perform(post("/api/pedidos")
            .with(jwt().jwt(j -> j.claim("usuarioId", uid())).authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))
            .contentType("application/json").content(json(items)))
            .andExpect(status().isBadRequest());
        assertEquals(antes, pedidos.listarPorUsuario(uid()).size());
        for (Producto anterior : snapshots) {
            Producto actual = productos.findById(anterior.getId()).orElseThrow();
            assertEquals(anterior.getStock(), actual.getStock());
            assertEquals(anterior.getVersion(), actual.getVersion());
        }
    }
    @Test void mayorImporteClpEnteroPersisteExacto() {
        Producto primero = producto("1000000000", 9), segundo = producto("999999999", 1);
        var request = new PedidoService.CrearPedidoRequest(List.of(
            new PedidoService.ItemRequest(primero.getId(), 9), new PedidoService.ItemRequest(segundo.getId(), 1)),
            "Calle Ficticia 123", "SIMULADO", true);
        var creado = pedidos.crearPedido(uid(), request);
        var guardado = pedidos.buscarPorId(creado.pedidoId());
        assertEquals(0, new BigDecimal("9999999999").compareTo(guardado.subtotal()));
        assertEquals(0, new BigDecimal("9999999999").compareTo(guardado.total()));
        assertEquals(0, guardado.costoDespacho().signum());
        assertEquals(0, productos.findById(primero.getId()).orElseThrow().getStock());
        assertEquals(0, productos.findById(segundo.getId()).orElseThrow().getStock());
    }
    @Test void mayorSubtotalDeUnaLineaPersisteExacto() {
        Producto p = producto("999999999", 10);
        var creado = pedidos.crearPedido(uid(), new PedidoService.CrearPedidoRequest(
            List.of(new PedidoService.ItemRequest(p.getId(), 10)), "Calle Ficticia 123", "SIMULADO", true));
        var guardado = pedidos.buscarPorId(creado.pedidoId());
        assertEquals(0, new BigDecimal("9999999990").compareTo(guardado.detalles().get(0).subtotal()));
    }
    @Test void despachoMantieneTotalExactoEnFronteraDeGratuidad() {
        for (String precio : List.of("49999", "50000")) {
            Producto p = producto(precio, 1);
            var creado = pedidos.crearPedido(uid(), solicitud(p));
            var guardado = pedidos.buscarPorId(creado.pedidoId());
            BigDecimal despacho = new BigDecimal(precio.equals("49999") ? "3500" : "0");
            assertEquals(0, despacho.compareTo(guardado.costoDespacho()));
            assertEquals(0, new BigDecimal(precio).add(despacho).compareTo(guardado.total()));
            assertTrue(guardado.total().compareTo(new BigDecimal("9999999999.99")) <= 0);
        }
    }
    @Test void cancelacionHastaMaximoExactoEsValida() {
        Producto p = producto("1000", Integer.MAX_VALUE);
        var creado = pedidos.crearPedido(uid(), solicitud(p));
        pedidos.cambiarEstado(creado.pedidoId(), Pedido.Estado.CANCELADO);
        assertEquals(Integer.MAX_VALUE, productos.findById(p.getId()).orElseThrow().getStock());
        assertEquals("CANCELADO", pedidos.buscarPorId(creado.pedidoId()).estado());
    }
    @Test void subtotalAcumuladoFueraDecimalEs400YRevierteDescuentos() throws Exception {
        Producto primero = producto("1000000000", 9), segundo = producto("1000000000", 1);
        compraEs400SinEfectos(List.of(new PedidoService.ItemRequest(primero.getId(), 9),
            new PedidoService.ItemRequest(segundo.getId(), 1)));
    }
    @Test void subtotalLineaFueraDecimalEs400YRevierteDescuentos() throws Exception {
        Producto primero = producto("1000", 2), grande = producto("1000000000", 10);
        compraEs400SinEfectos(List.of(new PedidoService.ItemRequest(primero.getId(), 1),
            new PedidoService.ItemRequest(grande.getId(), 10)));
    }
    @Test void cancelacionConOverflowEs409SinCambios() throws Exception {
        Producto p = producto("1000", 2);
        var pedido = pedidos.crearPedido(uid(), solicitud(p));
        reponerAlMaximo(p);
        Long version = productos.findById(p.getId()).orElseThrow().getVersion();
        cancelarEs409(pedido.pedidoId());
        assertEquals(Integer.MAX_VALUE, productos.findById(p.getId()).orElseThrow().getStock());
        assertEquals(version, productos.findById(p.getId()).orElseThrow().getVersion());
        assertEquals("CONFIRMADO", pedidos.buscarPorId(pedido.pedidoId()).estado());
    }
}
