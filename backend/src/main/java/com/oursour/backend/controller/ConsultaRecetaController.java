package com.oursour.backend.controller;
import com.oursour.backend.model.EventoMetrica;
import com.oursour.backend.repository.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/recetas")
public class ConsultaRecetaController {
    private final RecetaRepository recetas;
    private final EventoMetricaRepository eventos;
    public ConsultaRecetaController(RecetaRepository recetas, EventoMetricaRepository eventos) { this.recetas=recetas; this.eventos=eventos; }
    @PostMapping("/{id}/consulta")
    @PreAuthorize("hasAnyRole('CLIENTE','ADMIN')")
    @Transactional
    public ResponseEntity<Void> registrar(@PathVariable Long id) {
        var receta=recetas.findById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"No existe la receta"));
        EventoMetrica evento=new EventoMetrica(); evento.setTipo(EventoMetrica.Tipo.CONSULTA); evento.setReceta(receta); eventos.save(evento);
        return ResponseEntity.noContent().build();
    }
}
