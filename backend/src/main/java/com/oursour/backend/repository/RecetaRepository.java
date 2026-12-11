package com.oursour.backend.repository;

import com.oursour.backend.model.Receta;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecetaRepository extends JpaRepository<Receta, Long> {

    Optional<Receta> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    List<Receta> findByNombreContainingIgnoreCase(String nombre);

    List<Receta> findByDisponibleTrue();

    List<Receta> findAllByOrderByNombreAsc();
}