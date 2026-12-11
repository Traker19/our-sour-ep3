package com.oursour.backend.service;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PedidoService {

    private final jakarta.persistence.EntityManager entityManager;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoService(
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detalleRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository, jakarta.persistence.EntityManager entityManager) {
        this.entityManager = entityManager;

        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public record ItemRequest(
            Long productoId,
            Integer cantidad
    ) {}

    public record CrearPedidoRequest(
            List<ItemRequest> productos, String direccion, String metodoPago, Boolean pagoExitoso
    ) {
        public CrearPedidoRequest(List<ItemRequest> productos) { this(productos, null, null, null); }
    }

    public record DetalleResponse(
            Long productoId,
            String nombreProducto,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal subtotal
    ) {}

    public record PedidoResponse(
            Long pedidoId,
            Long usuarioId,
            LocalDateTime fecha,
            String estado,
            BigDecimal total,
            List<DetalleResponse> detalles,
            BigDecimal subtotal, BigDecimal costoDespacho, String direccion
    ) {}

    // ==========================================
    // CREAR PEDIDO
    // ==========================================

    @Transactional
    public PedidoResponse crearPedido(
            Long usuarioId,
            CrearPedidoRequest request) {

        if (usuarioId == null) {
            throw new IllegalArgumentException(
                    "No se pudo identificar al usuario"
            );
        }

        if (request == null ||
                request.productos() == null ||
                request.productos().isEmpty()) {

            throw new IllegalArgumentException(
                    "Debes agregar al menos un producto"
            );
        }

        if (request.direccion() == null || request.direccion().isBlank() || request.direccion().length() > 500) {
            throw new IllegalArgumentException("Debes indicar una direccion ficticia de hasta 500 caracteres");
        }
        if (!"SIMULADO".equals(request.metodoPago()) || !Boolean.TRUE.equals(request.pagoExitoso())) {
            throw new IllegalArgumentException("Se requiere pago SIMULADO exitoso explicito; no se realizo ningun cargo");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el usuario con ID: " + usuarioId
                ));

        Set<Long> productosRegistrados = new HashSet<>();

        for (ItemRequest item : request.productos()) {

            if (item == null ||
                    item.productoId() == null ||
                    item.productoId() <= 0 ||
                    item.cantidad() == null ||
                    item.cantidad() <= 0) {

                throw new IllegalArgumentException(
                        "Los productos y cantidades deben ser validos"
                );
            }

            if (!productosRegistrados.add(item.productoId())) {
                throw new IllegalArgumentException(
                        "No puedes repetir un producto en el mismo pedido"
                );
            }
        }

        List<ItemRequest> itemsOrdenados = request.productos()
                .stream()
                .sorted(Comparator.comparing(ItemRequest::productoId))
                .toList();

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setFecha(LocalDateTime.now());
        // A successful mock payment confirms the academic order (PDF MVP).
        pedido.setEstado(Pedido.Estado.CONFIRMADO);

        List<DetallePedido> detalles = new ArrayList<>();

        BigDecimal total = BigDecimal.ZERO;

        for (ItemRequest item : itemsOrdenados) {

            descartarProductoPrecargado(item.productoId());
            Producto producto = productoRepository
                    .buscarPorIdConBloqueo(item.productoId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No existe el producto con ID: " + item.productoId()
                    ));

            if (!Boolean.TRUE.equals(producto.getDisponible())) {
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                        "El producto no esta disponible: " +
                        producto.getNombre()
                );
            }

            if (producto.getStock() == null ||
                    producto.getStock() < item.cantidad()) {

                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                        "Stock insuficiente para: " +
                        producto.getNombre()
                );
            }

            ProductoService.validarPrecioClp(producto.getPrecio());
            BigDecimal subtotal = validarImporte(producto.getPrecio()
                    .multiply(BigDecimal.valueOf(item.cantidad())));

            DetallePedido detalle = new DetallePedido();

            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(item.cantidad());
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setSubtotal(subtotal);

            detalles.add(detalle);

            total = validarImporte(total.add(subtotal));

            producto.setStock(
                    producto.getStock() - item.cantidad()
            );

            productoRepository.save(producto);
        }

        pedido.setSubtotal(total);
        pedido.setCostoDespacho(total.compareTo(new BigDecimal("50000")) >= 0 ? BigDecimal.ZERO : new BigDecimal("3500"));
        pedido.setDireccion(request.direccion().trim());
        pedido.setTotal(validarImporte(total.add(pedido.getCostoDespacho())));

        Pedido pedidoGuardado = pedidoRepository.save(pedido);

        detalleRepository.saveAll(detalles);

        return construirRespuesta(pedidoGuardado);
    }

    // ==========================================
    // BUSCAR PEDIDO
    // ==========================================

    @Transactional(readOnly = true)
    public PedidoResponse buscarPorId(Long id) {

        Pedido pedido = obtenerPedido(id);

        return construirRespuesta(pedido);
    }

    // ==========================================
    // PEDIDOS DEL CLIENTE
    // ==========================================

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarPorUsuario(Long usuarioId) {

        if (!usuarioRepository.existsById(usuarioId)) {
            throw new IllegalArgumentException(
                    "No existe el usuario con ID: " + usuarioId
            );
        }

        return pedidoRepository
                .findByUsuarioIdOrderByFechaDesc(usuarioId)
                .stream()
                .map(this::construirRespuesta)
                .toList();
    }

    // ==========================================
    // TODOS LOS PEDIDOS - ADMIN
    // ==========================================

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarTodos() {

        return pedidoRepository
                .findAllByOrderByFechaDesc()
                .stream()
                .map(this::construirRespuesta)
                .toList();
    }

    // ==========================================
    // CAMBIAR ESTADO
    // ==========================================

    @Transactional
    public PedidoResponse cambiarEstado(
            Long pedidoId,
            Pedido.Estado nuevoEstado) {

        Pedido pedido = pedidoRepository.buscarPorIdConBloqueo(pedidoId)
                .orElseThrow(() -> new IllegalArgumentException("No existe el pedido con ID: " + pedidoId));

        entityManager.detach(pedido);
        pedido = pedidoRepository.buscarPorIdConBloqueo(pedidoId).orElseThrow();
        if (nuevoEstado == null) {
            throw new IllegalArgumentException(
                    "Debes indicar un estado"
            );
        }

        Pedido.Estado estadoActual = pedido.getEstado();

        if (estadoActual == nuevoEstado) {
            return construirRespuesta(pedido);
        }

        if (!transicionPermitida(estadoActual, nuevoEstado)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                    "No se permite cambiar el estado de " +
                    estadoActual + " a " + nuevoEstado
            );
        }

        if (nuevoEstado == Pedido.Estado.CANCELADO) {

            List<DetallePedido> detalles =
                    detalleRepository.findByPedidoId(pedidoId);

            List<DetallePedido> detallesOrdenados = detalles.stream()
                    .sorted(Comparator.comparing(
                            detalle -> detalle.getProducto().getId()
                    ))
                    .toList();

            for (DetallePedido detalle : detallesOrdenados) {

                descartarProductoPrecargado(detalle.getProducto().getId());
                Producto producto = productoRepository
                        .buscarPorIdConBloqueo(
                                detalle.getProducto().getId()
                        )
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No existe el producto del pedido"
                        ));

                try {
                    producto.setStock(Math.addExact(producto.getStock(), detalle.getCantidad()));
                } catch (ArithmeticException ex) {
                    throw new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.CONFLICT,
                            "La reposicion supera el stock maximo permitido");
                }

                productoRepository.save(producto);
            }
        }

        pedido.setEstado(nuevoEstado);

        return construirRespuesta(
                pedidoRepository.save(pedido)
        );
    }

    // ==========================================
    // REGLAS DE TRANSICION
    // ==========================================

    private static BigDecimal validarImporte(BigDecimal importe) {
        // Matches the existing DECIMAL(12,2) columns; CLP prices are integral.
        if (importe.signum() < 0 || importe.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("El importe supera el limite monetario de 9999999999.99 CLP");
        }
        return importe;
    }

    private void descartarProductoPrecargado(Long id) {
        // Detach BEFORE the locking query. A cached older @Version otherwise
        // conflicts while Hibernate hydrates the current row after another sale.
        Producto cached = entityManager.getReference(Producto.class, id);
        if (cached != null) entityManager.detach(cached);
    }

    private boolean transicionPermitida(
            Pedido.Estado actual,
            Pedido.Estado siguiente) {

        return switch (actual) {

            case PENDIENTE ->
                    siguiente == Pedido.Estado.CONFIRMADO ||
                    siguiente == Pedido.Estado.CANCELADO;

            case CONFIRMADO ->
                    siguiente == Pedido.Estado.EN_PREPARACION ||
                    siguiente == Pedido.Estado.CANCELADO;

            case EN_PREPARACION ->
                    siguiente == Pedido.Estado.ENTREGADO ||
                    siguiente == Pedido.Estado.CANCELADO;

            case ENTREGADO, CANCELADO -> false;
        };
    }

    // ==========================================
    // OBTENER ENTIDAD
    // ==========================================

    private Pedido obtenerPedido(Long id) {

        return pedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el pedido con ID: " + id
                ));
    }

    // ==========================================
    // CONSTRUIR RESPUESTA
    // ==========================================

    private PedidoResponse construirRespuesta(Pedido pedido) {

        List<DetalleResponse> detalles =
                detalleRepository.findByPedidoId(pedido.getId())
                        .stream()
                        .map(detalle -> new DetalleResponse(
                                detalle.getProducto().getId(),
                                detalle.getProducto().getNombre(),
                                detalle.getCantidad(),
                                detalle.getPrecioUnitario(),
                                detalle.getSubtotal()
                        ))
                        .toList();

        return new PedidoResponse(
                pedido.getId(),
                pedido.getUsuario().getId(),
                pedido.getFecha(),
                pedido.getEstado().name(),
                pedido.getTotal(),
                detalles,
                pedido.getSubtotal(), pedido.getCostoDespacho(), pedido.getDireccion()
        );
    }
}