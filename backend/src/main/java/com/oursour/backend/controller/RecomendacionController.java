package com.oursour.backend.controller;

import com.oursour.backend.service.RecomendacionService;
import com.oursour.backend.service.RecomendacionService.RecomendacionResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recomendaciones")
public class RecomendacionController {

    private final RecomendacionService service;

    public RecomendacionController(RecomendacionService service) {
        this.service = service;
    }

    public record RecomendacionRequest(
        List<Long> ingredientes
    ) {}

    @PostMapping
    public ResponseEntity<List<RecomendacionResponse>> recomendar(
            @RequestBody RecomendacionRequest request) {

        return ResponseEntity.ok(
            service.recomendar(request.ingredientes())
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarError(
            IllegalArgumentException ex) {

        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(Map.of("error", ex.getMessage()));
    }
}