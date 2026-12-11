package com.oursour.backend.service;

import com.oursour.backend.model.Receta;
import com.oursour.backend.model.RecetaIngrediente;
import com.oursour.backend.repository.RecetaRepository;
import com.oursour.backend.repository.RecetaIngredienteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RecomendacionService {

    private final com.oursour.backend.repository.IngredienteRepository ingredienteRepository;
    private final com.oursour.backend.repository.EventoMetricaRepository eventoRepository;
    private final RecetaRepository recetaRepository;
    private final RecetaIngredienteRepository relacionRepository;

    public RecomendacionService(
            RecetaRepository recetaRepository,
            RecetaIngredienteRepository relacionRepository,
            com.oursour.backend.repository.IngredienteRepository ingredienteRepository,
            com.oursour.backend.repository.EventoMetricaRepository eventoRepository) {
        this.eventoRepository = eventoRepository;
        this.ingredienteRepository = ingredienteRepository;

        this.recetaRepository = recetaRepository;
        this.relacionRepository = relacionRepository;
    }

    public record RecomendacionResponse(
            Long recetaId,
            String nombreReceta,
            Integer ingredientesTotales,
            Integer ingredientesDisponibles,
            Integer ingredientesFaltantes,
            Double porcentajeCoincidencia,
            List<String> faltantes,
            List<Dosificacion> faltantesDetalle,
            List<Dosificacion> dosificacion
    ) {}

    public record Dosificacion(Long ingredienteId, String nombre, Double cantidad, String unidad, Long productoId) {
        static Dosificacion de(RecetaIngrediente relacion) {
            var i = relacion.getIngrediente();
            return new Dosificacion(i.getId(), i.getNombre(), relacion.getCantidad(), relacion.getUnidadMedida(), i.getProductoId());
        }
    }

    @Transactional
    public List<RecomendacionResponse> recomendar(
            List<Long> ingredientesUsuario) {

        if (ingredientesUsuario != null && ingredientesUsuario.size() > 200) throw new IllegalArgumentException("Seleccion limitada a 200 ingredientes");
        if (ingredientesUsuario == null ||
                ingredientesUsuario.isEmpty()) {

            throw new IllegalArgumentException(
                "Debes proporcionar al menos un ingrediente"
            );
        }

        if (ingredientesUsuario.stream().anyMatch(
                id -> id == null || id <= 0)) {

            throw new IllegalArgumentException(
                "Los identificadores de ingredientes deben ser validos"
            );
        }

        Set<Long> disponibles = new HashSet<>(ingredientesUsuario);
        var seleccionados = ingredienteRepository.findAllById(disponibles);
        if (seleccionados.size() != disponibles.size() || seleccionados.stream().anyMatch(i -> !Boolean.TRUE.equals(i.getDisponible()))) {
            throw new IllegalArgumentException("Seleccion de ingredientes inexistentes o no disponibles");
        }

        List<Receta> recetas = recetaRepository.findByDisponibleTrue();

        List<RecomendacionResponse> resultados = new ArrayList<>();

        for (Receta receta : recetas) {

            List<RecetaIngrediente> relaciones =
                    relacionRepository.findByRecetaId(receta.getId());

            if (relaciones.isEmpty()) {
                continue;
            }

            int total = relaciones.size();
            int encontrados = 0;

            List<String> faltantes = new ArrayList<>();

            for (RecetaIngrediente relacion : relaciones) {

                Long ingredienteId =
                        relacion.getIngrediente().getId();

                if (disponibles.contains(ingredienteId)) {
                    encontrados++;
                } else {
                    faltantes.add(
                        relacion.getIngrediente().getNombre()
                    );
                }
            }

            // Solo recomendamos recetas con alguna coincidencia
            if (encontrados == 0) {
                continue;
            }

            double porcentaje =
                    Math.round((encontrados * 10000.0) / total)
                    / 100.0;

            resultados.add(new RecomendacionResponse(
                receta.getId(),
                receta.getNombre(),
                total,
                encontrados,
                total - encontrados,
                porcentaje,
                faltantes,
                relaciones.stream().filter(r -> !disponibles.contains(r.getIngrediente().getId())).map(Dosificacion::de).toList(),
                relaciones.stream().map(Dosificacion::de).toList()
            ));
        }

        resultados.sort(
            Comparator.comparing(
                RecomendacionResponse::porcentajeCoincidencia
            ).reversed()
        );

        var evento = new com.oursour.backend.model.EventoMetrica();
        evento.setTipo(com.oursour.backend.model.EventoMetrica.Tipo.BUSQUEDA);
        evento.setIngredientes(disponibles.stream().sorted().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
        eventoRepository.save(evento);
        return resultados;
    }
}