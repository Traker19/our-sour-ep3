package com.oursour.backend.service;

import com.oursour.backend.model.Ingrediente;
import com.oursour.backend.repository.IngredienteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IngredienteService {

    private final IngredienteRepository ingredienteRepository;
    private final com.oursour.backend.repository.ProductoRepository productoRepository;

    // INYECCIÓN DE DEPENDENCIAS
    public IngredienteService(IngredienteRepository ingredienteRepository, com.oursour.backend.repository.ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
        this.ingredienteRepository = ingredienteRepository;
    }

    // REGISTRAR UN INGREDIENTE
    @Transactional
    public Ingrediente registrarIngrediente(Ingrediente ingrediente) {

        validarIngrediente(ingrediente);

        String nombre = ingrediente.getNombre().trim();

        if (ingredienteRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException(
                "Ya existe un ingrediente con ese nombre"
            );
        }

        ingrediente.setId(null);
        ingrediente.setNombre(nombre);

        if (ingrediente.getDisponible() == null) {
            ingrediente.setDisponible(true);
        }

        return ingredienteRepository.save(ingrediente);
    }

    // LISTAR TODOS LOS INGREDIENTES
    @Transactional(readOnly = true)
    public List<Ingrediente> listarIngredientes() {
        return ingredienteRepository.findAllByOrderByNombreAsc();
    }

    // BUSCAR INGREDIENTE POR ID
    @Transactional(readOnly = true)
    public Ingrediente buscarPorId(Long id) {

        return ingredienteRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe un ingrediente con ID: " + id
            ));
    }

    // BUSCAR INGREDIENTES POR NOMBRE
    @Transactional(readOnly = true)
    public List<Ingrediente> buscarPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                "Debes ingresar un nombre para buscar"
            );
        }

        return ingredienteRepository
            .findByNombreContainingIgnoreCase(nombre.trim());
    }

    // LISTAR INGREDIENTES DISPONIBLES
    @Transactional(readOnly = true)
    public List<Ingrediente> listarDisponibles() {
        return ingredienteRepository.findByDisponibleTrue();
    }

    // ACTUALIZAR UN INGREDIENTE
    @Transactional
    public Ingrediente actualizarIngrediente(
            Long id,
            Ingrediente datosActualizados) {

        validarIngrediente(datosActualizados);

        Ingrediente ingrediente = buscarPorId(id);

        String nuevoNombre = datosActualizados.getNombre().trim();

        ingredienteRepository.findByNombreIgnoreCase(nuevoNombre)
            .ifPresent(existente -> {
                if (!existente.getId().equals(id)) {
                    throw new IllegalArgumentException(
                        "Ya existe otro ingrediente con ese nombre"
                    );
                }
            });

        ingrediente.setClasificacion(datosActualizados.getClasificacion());
        ingrediente.setProductoId(datosActualizados.getProductoId());
        ingrediente.setNombre(nuevoNombre);
        ingrediente.setDescripcion(datosActualizados.getDescripcion());

        if (datosActualizados.getDisponible() != null) {
            ingrediente.setDisponible(datosActualizados.getDisponible());
        }

        return ingredienteRepository.save(ingrediente);
    }

    // ELIMINAR UN INGREDIENTE
    @Transactional
    public void eliminarIngrediente(Long id) {

        Ingrediente ingrediente = buscarPorId(id);

        ingredienteRepository.delete(ingrediente);
    }

    // VALIDACIONES DEL INGREDIENTE
    private void validarIngrediente(Ingrediente ingrediente) {

        if (ingrediente == null) {
            throw new IllegalArgumentException(
                "Los datos del ingrediente son obligatorios"
            );
        }

        if (ingrediente.getClasificacion() == null) throw new IllegalArgumentException("La clasificacion es obligatoria");
        if (ingrediente.getProductoId() != null && (ingrediente.getProductoId() <= 0 || !productoRepository.existsById(ingrediente.getProductoId()))) {
            throw new IllegalArgumentException("El producto asociado no existe");
        }
        if (ingrediente.getNombre() == null ||
                ingrediente.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                "El nombre del ingrediente es obligatorio"
            );
        }

        if (ingrediente.getNombre().trim().length() > 100) {
            throw new IllegalArgumentException(
                "El nombre no puede superar los 100 caracteres"
            );
        }

        if (ingrediente.getDescripcion() != null &&
                ingrediente.getDescripcion().length() > 255) {

            throw new IllegalArgumentException(
                "La descripción no puede superar los 255 caracteres"
            );
        }
    }
}