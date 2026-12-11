package com.oursour.backend.controller;
import com.oursour.backend.service.MetricaService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
@RestController
@RequestMapping("/api/admin/metricas")
@PreAuthorize("hasRole('ADMIN')")
public class MetricaController {
    private final MetricaService service;
    public MetricaController(MetricaService service) { this.service=service; }
    @GetMapping public MetricaService.Metricas obtener() { return service.obtener(); }
}
