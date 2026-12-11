package com.oursour.backend.repository;

import com.oursour.backend.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT p FROM Pedido p WHERE p.id = :id")
    java.util.Optional<Pedido> buscarPorIdConBloqueo(@org.springframework.data.repository.query.Param("id") Long id);


    // Buscar todos los pedidos de un usuario,
    // ordenados desde el mas reciente.
    List<Pedido> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

    // Listar todos los pedidos,
    // ordenados desde el mas reciente.
    List<Pedido> findAllByOrderByFechaDesc();
}