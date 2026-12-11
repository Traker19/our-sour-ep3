package com.oursour.backend.controller;

import com.oursour.backend.model.Receta;
import com.oursour.backend.service.RecetaService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recetas")
public class RecetaController {

    private final RecetaService recetaService;

    public RecetaController(RecetaService recetaService) {
        this.recetaService = recetaService;
    }

    // CREAR RECETA
    @PostMapping
    public ResponseEntity<Receta> registrar(
            @RequestBody Receta receta) {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(recetaService.registrarReceta(receta));
    }

    // LISTAR RECETAS
    @GetMapping
    public ResponseEntity<List<Receta>> listar() {

        return ResponseEntity.ok(
            recetaService.listarRecetas()
        );
    }

    // BUSCAR POR NOMBRE
    @GetMapping("/buscar")
    public ResponseEntity<List<Receta>> buscarPorNombre(
            @RequestParam String nombre) {

        return ResponseEntity.ok(
            recetaService.buscarPorNombre(nombre)
        );
    }

    // LISTAR DISPONIBLES
    @GetMapping("/disponibles")
    public ResponseEntity<List<Receta>> disponibles() {

        return ResponseEntity.ok(
            recetaService.listarDisponibles()
        );
    }

    // BUSCAR POR ID
    @GetMapping("/{id}")
    public ResponseEntity<Receta> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
            recetaService.buscarPorId(id)
        );
    }

    // ACTUALIZAR RECETA
    @PutMapping("/{id}")
    public ResponseEntity<Receta> actualizar(
            @PathVariable Long id,
            @RequestBody Receta receta) {

        return ResponseEntity.ok(
            recetaService.actualizarReceta(id, receta)
        );
    }

    // ELIMINAR RECETA
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id) {

        recetaService.eliminarReceta(id);

        return ResponseEntity.noContent().build();
    }

    // MANEJO DE ERRORES
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarError(
            IllegalArgumentException ex) {

        HttpStatus estado = ex.getMessage() != null
                && ex.getMessage().startsWith("No existe una receta")
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;

        return ResponseEntity
            .status(estado)
            .body(Map.of("error", ex.getMessage()));
    }
}