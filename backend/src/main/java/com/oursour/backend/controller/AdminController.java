package com.oursour.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    // ENDPOINT EXCLUSIVO PARA ADMINISTRADORES
    @GetMapping("/panel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> obtenerPanel() {

        Map<String, String> respuesta = Map.of(
                "mensaje", "Bienvenido al panel de administración OUR SOUR",
                "acceso", "AUTORIZADO",
                "rolRequerido", "ADMIN"
        );

        return ResponseEntity.ok(respuesta);
    }
}