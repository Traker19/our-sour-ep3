package com.oursour.backend.service;

import com.oursour.backend.model.Ingrediente;
import com.oursour.backend.model.Receta;
import com.oursour.backend.model.RecetaIngrediente;

import com.oursour.backend.repository.IngredienteRepository;
import com.oursour.backend.repository.RecetaRepository;
import com.oursour.backend.repository.RecetaIngredienteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecetaIngredienteService {

    private final RecetaIngredienteRepository relacionRepository;
    private final RecetaRepository recetaRepository;
    private final IngredienteRepository ingredienteRepository;

    public RecetaIngredienteService(
            RecetaIngredienteRepository relacionRepository,
            RecetaRepository recetaRepository,
            IngredienteRepository ingredienteRepository) {

        this.relacionRepository = relacionRepository;
        this.recetaRepository = recetaRepository;
        this.ingredienteRepository = ingredienteRepository;
    }

    @Transactional
    public RecetaIngrediente agregarIngrediente(
            Long recetaId,
            Long ingredienteId,
            Double cantidad,
            String unidadMedida) {

        if (recetaId == null || ingredienteId == null) {
            throw new IllegalArgumentException(
                "Debes indicar la receta y el ingrediente"
            );
        }

        if (cantidad == null || !Double.isFinite(cantidad) ||
                cantidad <= 0) {

            throw new IllegalArgumentException(
                "La cantidad debe ser mayor que cero"
            );
        }

        if (unidadMedida == null || unidadMedida.isBlank()) {
            throw new IllegalArgumentException(
                "La unidad de medida es obligatoria"
            );
        }

        if (unidadMedida.trim().length() > 50) {
            throw new IllegalArgumentException(
                "La unidad de medida no puede superar 50 caracteres"
            );
        }

        Receta receta = recetaRepository.findById(recetaId)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe la receta con ID: " + recetaId
            ));

        Ingrediente ingrediente = ingredienteRepository
            .findById(ingredienteId)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe el ingrediente con ID: " + ingredienteId
            ));

        if (relacionRepository.existsByRecetaIdAndIngredienteId(
                recetaId, ingredienteId)) {

            throw new IllegalArgumentException(
                "Este ingrediente ya pertenece a la receta"
            );
        }

        RecetaIngrediente relacion = new RecetaIngrediente();

        relacion.setReceta(receta);
        relacion.setIngrediente(ingrediente);
        relacion.setCantidad(cantidad);
        relacion.setUnidadMedida(unidadMedida.trim());

        return relacionRepository.save(relacion);
    }

    @Transactional(readOnly = true)
    public List<RecetaIngrediente> listarPorReceta(Long recetaId) {

        if (!recetaRepository.existsById(recetaId)) {
            throw new IllegalArgumentException(
                "No existe la receta con ID: " + recetaId
            );
        }

        return relacionRepository.findByRecetaId(recetaId);
    }
}