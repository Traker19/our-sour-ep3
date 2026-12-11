package com.oursour.backend.service;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class MetricaService {
    private final EventoMetricaRepository eventos;
    private final IngredienteRepository ingredientes;
    public MetricaService(EventoMetricaRepository eventos, IngredienteRepository ingredientes) {
        this.eventos=eventos; this.ingredientes=ingredientes;
    }
    public record IngredienteMetrica(Long ingredienteId, String nombre, long selecciones) {}
    public record CombinacionMetrica(String ingredientes, long busquedas) {}
    public record RecetaMetrica(Long recetaId, String nombre, long consultas) {}
    public record TendenciaMetrica(String fecha, long busquedas) {}
    public record Metricas(List<IngredienteMetrica> ingredientesMasSeleccionados, List<CombinacionMetrica> combinacionesFrecuentes,
                          List<RecetaMetrica> recetasMasConsultadas, List<TendenciaMetrica> tendencias) {}

    @Transactional(readOnly=true)
    public Metricas obtener() {
        Map<Long,Long> seleccion = new HashMap<>(), consultas = new HashMap<>();
        Map<String,Long> combinaciones = new HashMap<>(), tendencias = new TreeMap<>();
        Map<Long,String> nombresRecetas = new HashMap<>(), nombresIngredientes = new HashMap<>();
        for (EventoMetrica e: eventos.findAll()) {
            if (e.getTipo()==EventoMetrica.Tipo.BUSQUEDA) {
                combinaciones.merge(e.getIngredientes(),1L,Long::sum);
                tendencias.merge(e.getFecha().toLocalDate().toString(),1L,Long::sum);
                for (String id: e.getIngredientes().split(",")) seleccion.merge(Long.valueOf(id),1L,Long::sum);
            } else if (e.getReceta()!=null) {
                consultas.merge(e.getReceta().getId(),1L,Long::sum);
                nombresRecetas.put(e.getReceta().getId(),e.getReceta().getNombre());
            }
        }
        ingredientes.findAllById(seleccion.keySet()).forEach(i -> nombresIngredientes.put(i.getId(),i.getNombre()));
        return new Metricas(
            seleccion.entrySet().stream().map(e -> new IngredienteMetrica(e.getKey(),nombresIngredientes.getOrDefault(e.getKey(),"Ingrediente eliminado"),e.getValue()))
                .sorted(Comparator.comparingLong(IngredienteMetrica::selecciones).reversed().thenComparing(IngredienteMetrica::ingredienteId)).toList(),
            combinaciones.entrySet().stream().map(e -> new CombinacionMetrica(e.getKey(),e.getValue()))
                .sorted(Comparator.comparingLong(CombinacionMetrica::busquedas).reversed().thenComparing(CombinacionMetrica::ingredientes)).toList(),
            consultas.entrySet().stream().map(e -> new RecetaMetrica(e.getKey(),nombresRecetas.get(e.getKey()),e.getValue()))
                .sorted(Comparator.comparingLong(RecetaMetrica::consultas).reversed().thenComparing(RecetaMetrica::recetaId)).toList(),
            tendencias.entrySet().stream().map(e -> new TendenciaMetrica(e.getKey(),e.getValue())).toList());
    }
}
