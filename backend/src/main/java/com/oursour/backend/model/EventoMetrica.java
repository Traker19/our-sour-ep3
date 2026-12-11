package com.oursour.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="eventos_metricas", indexes=@Index(name="idx_evento_tipo_fecha", columnList="tipo,fecha"))
public class EventoMetrica {
    public enum Tipo { BUSQUEDA, CONSULTA }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private Tipo tipo;
    @Column(nullable=false) private LocalDateTime fecha = LocalDateTime.now();
    @Column(length=4000) private String ingredientes;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="receta_id") private Receta receta;
    public EventoMetrica() {}
    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo=tipo; }
    public LocalDateTime getFecha() { return fecha; }
    public String getIngredientes() { return ingredientes; }
    public void setIngredientes(String ingredientes) { this.ingredientes=ingredientes; }
    public Receta getReceta() { return receta; }
    public void setReceta(Receta receta) { this.receta=receta; }
}
