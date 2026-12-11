package com.oursour.backend;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import com.oursour.backend.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecomendacionEp3Test {
    @Mock RecetaRepository recetas;
    @Mock RecetaIngredienteRepository relaciones;
    @Mock IngredienteRepository ingredientes;
    @Mock EventoMetricaRepository eventos;
    @InjectMocks RecomendacionService service;

    @Test void conservaPorcentajeYExponeDosificacionConAsociacionExplicita() throws Exception {
        Ingrediente base = new Ingrediente("Base citrica SIN ALCOHOL", "Demo", true); base.setId(1L);
        Ingrediente fruta = new Ingrediente("Limon", "Demo", true); fruta.setId(2L);
        // Reflection allows a behavioral RED against the old public API.
        assertNotNull(Ingrediente.class.getMethod("getClasificacion"));
        Ingrediente.class.getMethod("setProductoId", Long.class).invoke(base, 8L);
        when(ingredientes.findAllById(Set.of(2L))).thenReturn(List.of(fruta));
        Receta r = new Receta(); r.setId(3L); r.setNombre("Limonada demo");
        when(recetas.findByDisponibleTrue()).thenReturn(List.of(r));
        RecetaIngrediente a = new RecetaIngrediente(); a.setIngrediente(base); a.setCantidad(100.0); a.setUnidadMedida("ml");
        RecetaIngrediente b = new RecetaIngrediente(); b.setIngrediente(fruta); b.setCantidad(1.0); b.setUnidadMedida("unidad");
        when(relaciones.findByRecetaId(3L)).thenReturn(List.of(a,b));
        var result = service.recomendar(List.of(2L,2L)).get(0);
        assertEquals(50.0, result.porcentajeCoincidencia());
        assertEquals(List.of("Base citrica SIN ALCOHOL"), result.faltantes());
        var dosis = (List<?>) result.getClass().getMethod("dosificacion").invoke(result);
        var faltantes = (List<?>) result.getClass().getMethod("faltantesDetalle").invoke(result);
        assertEquals(2, dosis.size()); assertEquals(1, faltantes.size());
        var detalle = faltantes.get(0);
        assertEquals(8L, detalle.getClass().getMethod("productoId").invoke(detalle));
        assertEquals(100.0, detalle.getClass().getMethod("cantidad").invoke(detalle));
    }

    @Test void completasAntesDeParcialesYOmitirCeroCoincidencias() {
        Ingrediente a=new Ingrediente("Limon","Demo",true); a.setId(1L);
        Ingrediente b=new Ingrediente("Agua","Demo",true); b.setId(2L);
        when(ingredientes.findAllById(Set.of(1L))).thenReturn(List.of(a));
        Receta completa=new Receta(); completa.setId(1L); completa.setNombre("Completa");
        Receta parcial=new Receta(); parcial.setId(2L); parcial.setNombre("Parcial");
        Receta cero=new Receta(); cero.setId(3L); cero.setNombre("Sin coincidencias");
        RecetaIngrediente x=new RecetaIngrediente(); x.setIngrediente(a); x.setCantidad(1.0); x.setUnidadMedida("unidad");
        RecetaIngrediente y=new RecetaIngrediente(); y.setIngrediente(b); y.setCantidad(100.0); y.setUnidadMedida("ml");
        when(recetas.findByDisponibleTrue()).thenReturn(List.of(parcial,cero,completa));
        when(relaciones.findByRecetaId(1L)).thenReturn(List.of(x));
        when(relaciones.findByRecetaId(2L)).thenReturn(List.of(x,y));
        when(relaciones.findByRecetaId(3L)).thenReturn(List.of(y));
        var result=service.recomendar(List.of(1L));
        assertEquals(List.of(100.0,50.0),result.stream().map(RecomendacionService.RecomendacionResponse::porcentajeCoincidencia).toList());
        var evento=ArgumentCaptor.forClass(EventoMetrica.class); verify(eventos).save(evento.capture());
        assertEquals("1",evento.getValue().getIngredientes());
    }

    @Test void rechazaVaciosNulosNegativosYNoDisponiblesSinEventos() {
        assertThrows(IllegalArgumentException.class,() -> service.recomendar(null));
        assertThrows(IllegalArgumentException.class,() -> service.recomendar(List.of()));
        assertThrows(IllegalArgumentException.class,() -> service.recomendar(Arrays.asList(1L,null)));
        assertThrows(IllegalArgumentException.class,() -> service.recomendar(List.of(-1L)));
        Ingrediente i=new Ingrediente("No disponible","Demo",false); i.setId(1L);
        when(ingredientes.findAllById(Set.of(1L))).thenReturn(List.of(i));
        assertThrows(IllegalArgumentException.class,() -> service.recomendar(List.of(1L)));
        verifyNoInteractions(recetas,relaciones,eventos);
    }

    @Test void rechazaSeleccionInexistenteAntesDeBuscarRecetas() {
        assertThrows(IllegalArgumentException.class, () -> service.recomendar(List.of(99L)));
        verifyNoInteractions(recetas, relaciones, eventos);
    }
}
