package com.oursour.backend.controller;

import com.oursour.backend.model.Pedido;
import com.oursour.backend.service.PedidoService;
import com.oursour.backend.service.PedidoService.CrearPedidoRequest;
import com.oursour.backend.service.PedidoService.PedidoResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pedidos")
@PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    // ==========================================
    // CREAR PEDIDO
    // ==========================================

    @PostMapping
    public ResponseEntity<PedidoResponse> crear(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CrearPedidoRequest request) {

        Long usuarioId = obtenerUsuarioId(jwt);

        PedidoResponse pedido =
                pedidoService.crearPedido(usuarioId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(pedido);
    }

    // ==========================================
    // CONSULTAR MIS PEDIDOS
    // ==========================================

    @GetMapping("/mis-pedidos")
    public ResponseEntity<List<PedidoResponse>> misPedidos(
            @AuthenticationPrincipal Jwt jwt) {

        Long usuarioId = obtenerUsuarioId(jwt);

        return ResponseEntity.ok(
                pedidoService.listarPorUsuario(usuarioId)
        );
    }

    // ==========================================
    // CONSULTAR TODOS LOS PEDIDOS - ADMIN
    // ==========================================

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PedidoResponse>> listarTodos() {

        return ResponseEntity.ok(
                pedidoService.listarTodos()
        );
    }

    // ==========================================
    // CONSULTAR PEDIDO POR ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> buscarPorId(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        Long usuarioId = obtenerUsuarioId(jwt);

        PedidoResponse pedido = pedidoService.buscarPorId(id);

        String rol = jwt.getClaimAsString("rol");

        boolean esAdministrador = "ADMIN".equals(rol);

        boolean esPropietario =
                pedido.usuarioId().equals(usuarioId);

        if (!esAdministrador && !esPropietario) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        return ResponseEntity.ok(pedido);
    }

    // ==========================================
    // CAMBIAR ESTADO - ADMIN
    // ==========================================

    public record EstadoRequest(
            Pedido.Estado estado
    ) {}

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PedidoResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestBody EstadoRequest request) {

        if (request == null || request.estado() == null) {
            throw new IllegalArgumentException(
                    "Debes indicar un estado valido"
            );
        }

        return ResponseEntity.ok(
                pedidoService.cambiarEstado(
                        id,
                        request.estado()
                )
        );
    }

    // ==========================================
    // OBTENER ID DEL USUARIO DESDE JWT
    // ==========================================

    private Long obtenerUsuarioId(Jwt jwt) {

        if (jwt == null) {
            throw new IllegalArgumentException(
                    "No se encontro el token del usuario"
            );
        }

        Number id = jwt.getClaim("usuarioId");

        if (id == null) {
            throw new IllegalArgumentException(
                    "El token no contiene el ID del usuario"
            );
        }

        return id.longValue();
    }

    // ==========================================
    // MANEJO DE ERRORES
    // ==========================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarError(
            IllegalArgumentException ex) {

        String mensaje = ex.getMessage() == null
                ? "Solicitud invalida"
                : ex.getMessage();

        HttpStatus estado = mensaje.startsWith("No existe")
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;

        return ResponseEntity
                .status(estado)
                .body(Map.of("error", mensaje));
    }
}