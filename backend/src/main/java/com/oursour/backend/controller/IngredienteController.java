package com.oursour.backend.controller;

import com.oursour.backend.model.Ingrediente;
import com.oursour.backend.service.IngredienteService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ingredientes")
public class IngredienteController {

    private final IngredienteService ingredienteService;

    // INYECCIÓN DE DEPENDENCIAS
    public IngredienteController(IngredienteService ingredienteService) {
        this.ingredienteService = ingredienteService;
    }

    // REGISTRAR INGREDIENTE
    @PostMapping
    public ResponseEntity<Ingrediente> registrar(
            @RequestBody Ingrediente ingrediente) {

        Ingrediente nuevo =
                ingredienteService.registrarIngrediente(ingrediente);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(nuevo);
    }

    // LISTAR TODOS LOS INGREDIENTES
    @GetMapping
    public ResponseEntity<List<Ingrediente>> listar() {

        return ResponseEntity.ok(
                ingredienteService.listarIngredientes()
        );
    }

    // BUSCAR INGREDIENTE POR ID
    @GetMapping("/{id}")
    public ResponseEntity<Ingrediente> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ingredienteService.buscarPorId(id)
        );
    }

    // BUSCAR INGREDIENTES POR NOMBRE
    @GetMapping("/buscar")
    public ResponseEntity<List<Ingrediente>> buscarPorNombre(
            @RequestParam String nombre) {

        return ResponseEntity.ok(
                ingredienteService.buscarPorNombre(nombre)
        );
    }

    // LISTAR INGREDIENTES DISPONIBLES
    @GetMapping("/disponibles")
    public ResponseEntity<List<Ingrediente>> disponibles() {

        return ResponseEntity.ok(
                ingredienteService.listarDisponibles()
        );
    }

    // ACTUALIZAR INGREDIENTE
    @PutMapping("/{id}")
    public ResponseEntity<Ingrediente> actualizar(
            @PathVariable Long id,
            @RequestBody Ingrediente ingrediente) {

        return ResponseEntity.ok(
                ingredienteService.actualizarIngrediente(id, ingrediente)
        );
    }

    // ELIMINAR INGREDIENTE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id) {

        ingredienteService.eliminarIngrediente(id);

        return ResponseEntity.noContent().build();
    }

    // MANEJAR ERRORES DE VALIDACIÓN Y BÚSQUEDA
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarError(
            IllegalArgumentException ex) {

        HttpStatus estado = ex.getMessage() != null
                && ex.getMessage().startsWith("No existe un ingrediente")
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;

        return ResponseEntity
                .status(estado)
                .body(Map.of("error", ex.getMessage()));
    }
}