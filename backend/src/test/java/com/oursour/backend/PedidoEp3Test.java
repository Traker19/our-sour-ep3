package com.oursour.backend;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import com.oursour.backend.service.PedidoService;
import com.oursour.backend.service.PedidoService.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoEp3Test {
    @Mock jakarta.persistence.EntityManager entityManager;
    @Mock PedidoRepository pedidos;
    @Mock DetallePedidoRepository detalles;
    @Mock ProductoRepository productos;
    @Mock UsuarioRepository usuarios;
    @InjectMocks PedidoService service;

    @Test void cancelacionRepetidaReponeStockUnaSolaVezConBloqueoDePedido() throws Exception {
        var lock = assertDoesNotThrow(() -> PedidoRepository.class.getMethod("buscarPorIdConBloqueo", Long.class), "Cancelacion necesita serializar el pedido");
        Usuario u = new Usuario(); u.setId(1L);
        Pedido pedido = new Pedido(); pedido.setId(5L); pedido.setUsuario(u);
        Producto producto = new Producto(); producto.setId(2L); producto.setStock(8);
        DetallePedido detalle = new DetallePedido(); detalle.setProducto(producto); detalle.setCantidad(2);
        when((Optional<Pedido>) lock.invoke(pedidos, 5L)).thenReturn(Optional.of(pedido));
        when(detalles.findByPedidoId(5L)).thenReturn(List.of(detalle));
        when(productos.buscarPorIdConBloqueo(2L)).thenReturn(Optional.of(producto));
        when(pedidos.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service.cambiarEstado(5L, Pedido.Estado.CANCELADO);
        service.cambiarEstado(5L, Pedido.Estado.CANCELADO);
        assertEquals(10, producto.getStock());
        verify(productos, times(1)).save(producto);
        verify(pedidos, never()).findById(anyLong());
    }

    @Test void stockInsuficienteEsConflictoHttp409() {
        Usuario u = new Usuario(); u.setId(1L);
        Producto p = new Producto(); p.setId(2L); p.setStock(0);
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(productos.buscarPorIdConBloqueo(2L)).thenReturn(Optional.of(p));
        var ex = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> service.crearPedido(1L, request("Calle Ficticia 123", "SIMULADO", true, 1)));
        assertEquals(409, ex.getStatusCode().value());
        verify(pedidos, never()).save(any()); verify(productos, never()).save(any());
    }

    @Test void envioGratisDesdeUmbralExacto() {
        Usuario u = new Usuario(); u.setId(1L);
        Producto p = new Producto(); p.setId(2L); p.setPrecio(new BigDecimal("10000")); p.setStock(10);
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(productos.buscarPorIdConBloqueo(2L)).thenReturn(Optional.of(p));
        when(pedidos.save(any())).thenAnswer(inv -> { Pedido pedido = inv.getArgument(0); pedido.setId(5L); return pedido; });
        var response = service.crearPedido(1L, request("Calle Ficticia 123", "SIMULADO", true, 5));
        assertEquals(0, new BigDecimal("50000").compareTo(response.total()));
    }

    @Test void clienteAntiguoSinDireccionNiPagoNoCreaPedido() {
        assertThrows(IllegalArgumentException.class, () -> service.crearPedido(1L, new CrearPedidoRequest(List.of(new ItemRequest(2L,1)))));
        verifyNoInteractions(usuarios, pedidos, productos, detalles);
    }

    static CrearPedidoRequest request(String direccion, String metodo, Boolean pago, int cantidad) {
        var constructor = assertDoesNotThrow(() -> CrearPedidoRequest.class.getConstructor(List.class, String.class, String.class, Boolean.class), "Falta contrato EP3 de despacho y pago simulado");
        return assertDoesNotThrow(() -> constructor.newInstance(List.of(new ItemRequest(2L,cantidad)), direccion, metodo, pago));
    }

    @Test void pagoFallidoNoConsultaNiModificaStock() {
        assertThrows(IllegalArgumentException.class, () -> service.crearPedido(1L, request("Calle Ficticia 123", "SIMULADO", false, 1)));
        verifyNoInteractions(usuarios, pedidos, productos, detalles);
    }

    @Test void pedidoCalculaDespachoEnServidor() throws Exception {
        Usuario u = new Usuario(); u.setId(1L);
        Producto p = new Producto(); p.setId(2L); p.setNombre("Mocktail SIN ALCOHOL"); p.setPrecio(new BigDecimal("10000")); p.setStock(10);
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(productos.buscarPorIdConBloqueo(2L)).thenReturn(Optional.of(p));
        when(pedidos.save(any())).thenAnswer(inv -> { Pedido pedido = inv.getArgument(0); pedido.setId(5L); return pedido; });
        var response = service.crearPedido(1L, request("Calle Ficticia 123", "SIMULADO", true, 2));
        assertEquals(0, new BigDecimal("23500").compareTo(response.total()));
        assertEquals(8, p.getStock());
        assertEquals(new BigDecimal("20000"), response.getClass().getMethod("subtotal").invoke(response));
        assertEquals("Calle Ficticia 123", response.getClass().getMethod("direccion").invoke(response));
        verify(productos, times(1)).save(p);
    }
}
