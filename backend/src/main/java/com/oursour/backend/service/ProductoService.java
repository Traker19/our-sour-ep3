package com.oursour.backend.service;

import com.oursour.backend.model.Producto;
import com.oursour.backend.repository.ProductoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    // ==========================================
    // REGISTRAR PRODUCTO
    // ==========================================

    @Transactional
    public Producto registrarProducto(Producto producto) {

        validarProducto(producto);

        String nombre = producto.getNombre().trim();

        if (productoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException(
                "Ya existe un producto con ese nombre"
            );
        }

        producto.setId(null);
        producto.setVersion(null);
        producto.setNombre(nombre);

        if (producto.getStock() == null) {
            producto.setStock(0);
        }

        if (producto.getDisponible() == null) {
            producto.setDisponible(true);
        }

        return productoRepository.save(producto);
    }

    // ==========================================
    // LISTAR PRODUCTOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Producto> listarProductos() {

        return productoRepository.findAllByOrderByNombreAsc();
    }

    // ==========================================
    // BUSCAR POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public Producto buscarPorId(Long id) {

        return productoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe un producto con ID: " + id
            ));
    }

    // ==========================================
    // BUSCAR POR NOMBRE
    // ==========================================

    @Transactional(readOnly = true)
    public List<Producto> buscarPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                "Debes ingresar un nombre para buscar"
            );
        }

        return productoRepository
            .findByNombreContainingIgnoreCase(nombre.trim());
    }

    // ==========================================
    // LISTAR PRODUCTOS DISPONIBLES
    // ==========================================

    @Transactional(readOnly = true)
    public List<Producto> listarDisponibles() {

        return productoRepository
            .findByDisponibleTrueAndStockGreaterThan(0);
    }

    // ==========================================
    // ACTUALIZAR PRODUCTO
    // ==========================================

    @Transactional
    public Producto actualizarProducto(Long id, Producto datos) {

        validarProducto(datos);

        if (datos.getVersion() == null) {
            throw new IllegalArgumentException("Debes enviar la version del producto que consultaste");
        }
        Producto producto = productoRepository.buscarPorIdConBloqueo(id)
            .orElseThrow(() -> new IllegalArgumentException("No existe un producto con ID: " + id));
        // A transaction may already have this entity cached. Reload under the lock
        // so a concurrent purchase cannot be overwritten with its stale stock.
        entityManager.refresh(producto, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (!java.util.Objects.equals(producto.getVersion(), datos.getVersion())) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.CONFLICT,
                "El producto cambio; actualiza el catalogo antes de editarlo");
        }

        String nuevoNombre = datos.getNombre().trim();

        productoRepository.findByNombreIgnoreCase(nuevoNombre)
            .ifPresent(existente -> {

                if (!existente.getId().equals(id)) {
                    throw new IllegalArgumentException(
                        "Ya existe otro producto con ese nombre"
                    );
                }
            });

        producto.setNombre(nuevoNombre);
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecio(datos.getPrecio());

        if (datos.getStock() != null) {
            producto.setStock(datos.getStock());
        }

        if (datos.getDisponible() != null) {
            producto.setDisponible(datos.getDisponible());
        }

        return productoRepository.save(producto);
    }

    // ==========================================
    // ELIMINAR PRODUCTO
    // ==========================================

    @Transactional
    public void eliminarProducto(Long id) {

        Producto producto = buscarPorId(id);

        productoRepository.delete(producto);
    }

    // ==========================================
    // VALIDACIONES
    // ==========================================

    public static void validarPrecioClp(BigDecimal precio) {
        if (precio == null || precio.signum() <= 0 ||
                precio.compareTo(new BigDecimal("1000000000")) > 0 ||
                precio.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("El precio CLP debe ser entero entre 1 y 1000000000");
        }
    }

    private void validarProducto(Producto producto) {

        if (producto == null) {
            throw new IllegalArgumentException(
                "Debes proporcionar los datos del producto"
            );
        }

        if (producto.getNombre() == null ||
                producto.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                "El nombre del producto es obligatorio"
            );
        }

        if (producto.getNombre().trim().length() > 150) {
            throw new IllegalArgumentException(
                "El nombre no puede superar 150 caracteres"
            );
        }

        if (producto.getDescripcion() != null &&
                producto.getDescripcion().length() > 1000) {

            throw new IllegalArgumentException(
                "La descripcion no puede superar 1000 caracteres"
            );
        }

        validarPrecioClp(producto.getPrecio());

        if (producto.getPrecio() == null ||
                producto.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                "El precio debe ser mayor que cero"
            );
        }

        if (producto.getStock() != null &&
                producto.getStock() < 0) {

            throw new IllegalArgumentException(
                "El stock no puede ser negativo"
            );
        }
    }
}