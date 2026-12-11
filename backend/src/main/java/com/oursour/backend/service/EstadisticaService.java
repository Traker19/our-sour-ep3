package com.oursour.backend.service;

import com.oursour.backend.model.Pedido;
import com.oursour.backend.model.Producto;

import com.oursour.backend.repository.UsuarioRepository;
import com.oursour.backend.repository.IngredienteRepository;
import com.oursour.backend.repository.RecetaRepository;
import com.oursour.backend.repository.ProductoRepository;
import com.oursour.backend.repository.PedidoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EstadisticaService {

    private final UsuarioRepository usuarioRepository;
    private final IngredienteRepository ingredienteRepository;
    private final RecetaRepository recetaRepository;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;

    public EstadisticaService(
            UsuarioRepository usuarioRepository,
            IngredienteRepository ingredienteRepository,
            RecetaRepository recetaRepository,
            ProductoRepository productoRepository,
            PedidoRepository pedidoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.recetaRepository = recetaRepository;
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
    }

    // RESPUESTA DEL PANEL ADMINISTRATIVO
    public record EstadisticaResponse(
            long totalUsuarios,
            long totalIngredientes,
            long totalRecetas,
            long totalProductos,
            long productosDisponibles,
            long totalPedidos,
            long pedidosPendientes,
            long pedidosEntregados,
            long pedidosCancelados,
            BigDecimal ventasTotales
    ) {}

    @Transactional(readOnly = true)
    public EstadisticaResponse obtenerEstadisticas() {

        // 1. CONTAR REGISTROS GENERALES
        long totalUsuarios = usuarioRepository.count();

        long totalIngredientes = ingredienteRepository.count();

        long totalRecetas = recetaRepository.count();

        long totalProductos = productoRepository.count();

        // 2. CONTAR PRODUCTOS DISPONIBLES
        List<Producto> productos =
                productoRepository.findAll();

        long productosDisponibles = productos.stream()
                .filter(producto ->
                        Boolean.TRUE.equals(producto.getDisponible())
                        && producto.getStock() != null
                        && producto.getStock() > 0
                )
                .count();

        // 3. OBTENER PEDIDOS
        List<Pedido> pedidos = pedidoRepository.findAll();

        long totalPedidos = pedidos.size();

        // 4. CONTAR PEDIDOS SEGUN ESTADO
        long pedidosPendientes = pedidos.stream()
                .filter(pedido ->
                        pedido.getEstado() == Pedido.Estado.PENDIENTE
                )
                .count();

        long pedidosEntregados = pedidos.stream()
                .filter(pedido ->
                        pedido.getEstado() == Pedido.Estado.ENTREGADO
                )
                .count();

        long pedidosCancelados = pedidos.stream()
                .filter(pedido ->
                        pedido.getEstado() == Pedido.Estado.CANCELADO
                )
                .count();

        // 5. CALCULAR VENTAS DE PEDIDOS ENTREGADOS
        BigDecimal ventasTotales = pedidos.stream()
                .filter(pedido ->
                        pedido.getEstado() == Pedido.Estado.ENTREGADO
                )
                .map(Pedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 6. DEVOLVER ESTADISTICAS
        return new EstadisticaResponse(
                totalUsuarios,
                totalIngredientes,
                totalRecetas,
                totalProductos,
                productosDisponibles,
                totalPedidos,
                pedidosPendientes,
                pedidosEntregados,
                pedidosCancelados,
                ventasTotales
        );
    }
}