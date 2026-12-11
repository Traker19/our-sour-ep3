package com.oursour.backend.repository;

import com.oursour.backend.model.RecetaIngrediente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecetaIngredienteRepository
        extends JpaRepository<RecetaIngrediente, Long> {

    List<RecetaIngrediente> findByRecetaId(Long recetaId);

    boolean existsByRecetaIdAndIngredienteId(
            Long recetaId,
            Long ingredienteId
    );
}