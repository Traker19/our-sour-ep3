package com.oursour.backend.controller;

import com.oursour.backend.model.Producto;
import com.oursour.backend.service.ProductoService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    // ==========================================
    // REGISTRAR PRODUCTO - SOLO ADMIN
    // ==========================================

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Producto> registrar(
            @RequestBody Producto producto) {

        Producto nuevo = productoService.registrarProducto(producto);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(nuevo);
    }

    // ==========================================
    // LISTAR PRODUCTOS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<Producto>> listar() {

        return ResponseEntity.ok(
            productoService.listarProductos()
        );
    }

    // ==========================================
    // BUSCAR POR NOMBRE
    // ==========================================

    @GetMapping("/buscar")
    public ResponseEntity<List<Producto>> buscarPorNombre(
            @RequestParam String nombre) {

        return ResponseEntity.ok(
            productoService.buscarPorNombre(nombre)
        );
    }

    // ==========================================
    // LISTAR DISPONIBLES
    // ==========================================

    @GetMapping("/disponibles")
    public ResponseEntity<List<Producto>> disponibles() {

        return ResponseEntity.ok(
            productoService.listarDisponibles()
        );
    }

    // ==========================================
    // BUSCAR POR ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<Producto> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
            productoService.buscarPorId(id)
        );
    }

    // ==========================================
    // ACTUALIZAR PRODUCTO - SOLO ADMIN
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Producto> actualizar(
            @PathVariable Long id,
            @RequestBody Producto producto) {

        return ResponseEntity.ok(
            productoService.actualizarProducto(id, producto)
        );
    }

    // ==========================================
    // ELIMINAR PRODUCTO - SOLO ADMIN
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id) {

        productoService.eliminarProducto(id);

        return ResponseEntity.noContent().build();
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