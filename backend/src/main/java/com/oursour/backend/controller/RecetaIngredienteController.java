package com.oursour.backend.controller;

import com.oursour.backend.model.RecetaIngrediente;
import com.oursour.backend.service.RecetaIngredienteService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recetas/{recetaId}/ingredientes")
public class RecetaIngredienteController {

    private final RecetaIngredienteService service;

    public RecetaIngredienteController(
            RecetaIngredienteService service) {

        this.service = service;
    }

    // DATOS QUE RECIBIMOS DESDE POSTMAN
    public record AgregarIngredienteRequest(
        Long ingredienteId,
        Double cantidad,
        String unidadMedida
    ) {}

    // AGREGAR INGREDIENTE A UNA RECETA
    @PostMapping
    public ResponseEntity<RecetaIngrediente> agregar(
            @PathVariable Long recetaId,
            @RequestBody AgregarIngredienteRequest request) {

        RecetaIngrediente relacion = service.agregarIngrediente(
            recetaId,
            request.ingredienteId(),
            request.cantidad(),
            request.unidadMedida()
        );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(relacion);
    }

    // CONSULTAR INGREDIENTES DE UNA RECETA
    @GetMapping
    public ResponseEntity<List<RecetaIngrediente>> listar(
            @PathVariable Long recetaId) {

        return ResponseEntity.ok(
            service.listarPorReceta(recetaId)
        );
    }

    // MANEJAR ERRORES DE VALIDACIÓN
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