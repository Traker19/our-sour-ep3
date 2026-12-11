package com.oursour.backend.repository;

import com.oursour.backend.model.Ingrediente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngredienteRepository
        extends JpaRepository<Ingrediente, Long> {

    // BUSCAR INGREDIENTE POR NOMBRE EXACTO
    Optional<Ingrediente> findByNombreIgnoreCase(String nombre);

    // COMPROBAR SI YA EXISTE UN INGREDIENTE
    boolean existsByNombreIgnoreCase(String nombre);

    // BUSCAR INGREDIENTES QUE CONTENGAN UN TEXTO
    List<Ingrediente> findByNombreContainingIgnoreCase(String nombre);

    // LISTAR INGREDIENTES DISPONIBLES
    List<Ingrediente> findByDisponibleTrue();

    // LISTAR INGREDIENTES ORDENADOS ALFABÉTICAMENTE
    List<Ingrediente> findAllByOrderByNombreAsc();
}