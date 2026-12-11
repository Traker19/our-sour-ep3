package com.oursour.backend.controller;

import com.oursour.backend.service.EstadisticaService;
import com.oursour.backend.service.EstadisticaService.EstadisticaResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/estadisticas")
@PreAuthorize("hasRole('ADMIN')")
public class EstadisticaController {

    private final EstadisticaService estadisticaService;

    public EstadisticaController(
            EstadisticaService estadisticaService) {

        this.estadisticaService = estadisticaService;
    }

    // CONSULTAR ESTADISTICAS DEL NEGOCIO
    @GetMapping
    public ResponseEntity<EstadisticaResponse> obtenerEstadisticas() {

        return ResponseEntity.ok(
                estadisticaService.obtenerEstadisticas()
        );
    }
}