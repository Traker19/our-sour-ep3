package com.oursour.backend.service;

import com.oursour.backend.model.Receta;
import com.oursour.backend.repository.RecetaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecetaService {

    private final RecetaRepository recetaRepository;

    public RecetaService(RecetaRepository recetaRepository) {
        this.recetaRepository = recetaRepository;
    }

    // CREAR RECETA
    @Transactional
    public Receta registrarReceta(Receta receta) {

        validarReceta(receta);

        String nombre = receta.getNombre().trim();

        if (recetaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException(
                "Ya existe una receta con ese nombre"
            );
        }

        receta.setId(null);
        receta.setNombre(nombre);

        if (receta.getDisponible() == null) {
            receta.setDisponible(true);
        }

        return recetaRepository.save(receta);
    }

    // LISTAR RECETAS
    @Transactional(readOnly = true)
    public List<Receta> listarRecetas() {
        return recetaRepository.findAllByOrderByNombreAsc();
    }

    // BUSCAR POR ID
    @Transactional(readOnly = true)
    public Receta buscarPorId(Long id) {

        return recetaRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe una receta con ID: " + id
            ));
    }

    // BUSCAR POR NOMBRE
    @Transactional(readOnly = true)
    public List<Receta> buscarPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                "Debes ingresar un nombre para buscar"
            );
        }

        return recetaRepository
            .findByNombreContainingIgnoreCase(nombre.trim());
    }

    // LISTAR DISPONIBLES
    @Transactional(readOnly = true)
    public List<Receta> listarDisponibles() {
        return recetaRepository.findByDisponibleTrue();
    }

    // ACTUALIZAR RECETA
    @Transactional
    public Receta actualizarReceta(Long id, Receta datos) {

        validarReceta(datos);

        Receta receta = buscarPorId(id);

        String nuevoNombre = datos.getNombre().trim();

        recetaRepository.findByNombreIgnoreCase(nuevoNombre)
            .ifPresent(existente -> {
                if (!existente.getId().equals(id)) {
                    throw new IllegalArgumentException(
                        "Ya existe otra receta con ese nombre"
                    );
                }
            });

        receta.setNombre(nuevoNombre);
        receta.setDescripcion(datos.getDescripcion());
        receta.setInstrucciones(datos.getInstrucciones());
        receta.setTiempoPreparacion(datos.getTiempoPreparacion());

        if (datos.getDisponible() != null) {
            receta.setDisponible(datos.getDisponible());
        }

        return recetaRepository.save(receta);
    }

    // ELIMINAR RECETA
    @Transactional
    public void eliminarReceta(Long id) {

        Receta receta = buscarPorId(id);

        recetaRepository.delete(receta);
    }

    // VALIDACIONES
    private void validarReceta(Receta receta) {

        if (receta == null) {
            throw new IllegalArgumentException(
                "Los datos de la receta son obligatorios"
            );
        }

        if (receta.getNombre() == null ||
                receta.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                "El nombre de la receta es obligatorio"
            );
        }

        if (receta.getNombre().trim().length() > 150) {
            throw new IllegalArgumentException(
                "El nombre no puede superar los 150 caracteres"
            );
        }

        if (receta.getDescripcion() != null &&
                receta.getDescripcion().length() > 1000) {

            throw new IllegalArgumentException(
                "La descripcion no puede superar los 1000 caracteres"
            );
        }

        if (receta.getInstrucciones() == null ||
                receta.getInstrucciones().isBlank()) {

            throw new IllegalArgumentException(
                "Las instrucciones son obligatorias"
            );
        }

        if (receta.getInstrucciones().length() > 3000) {
            throw new IllegalArgumentException(
                "Las instrucciones no pueden superar los 3000 caracteres"
            );
        }

        if (receta.getTiempoPreparacion() == null ||
                receta.getTiempoPreparacion() <= 0) {

            throw new IllegalArgumentException(
                "El tiempo de preparacion debe ser mayor a cero"
            );
        }
    }
}