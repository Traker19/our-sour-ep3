package com.oursour.backend;
import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import com.oursour.backend.service.IngredienteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class IngredienteEp3Test {
    @Mock IngredienteRepository ingredientes;
    @Mock ProductoRepository productos;
    @InjectMocks IngredienteService service;
    @Test void asociacionInexistenteSeRechazaAntesDeGuardar() {
        Ingrediente i=new Ingrediente("Demo","Ficticio",true); i.setProductoId(99L);
        assertThrows(IllegalArgumentException.class, () -> service.registrarIngrediente(i));
        verify(ingredientes,never()).save(any());
    }
    @Test void actualizacionConservaClasificacionYAsociacionExplicitas() {
        Ingrediente viejo=new Ingrediente("Anterior","Demo",true); viejo.setId(1L);
        Ingrediente nuevo=new Ingrediente("Nuevo","Demo",true); nuevo.setClasificacion(Ingrediente.Clasificacion.OUR_SOUR); nuevo.setProductoId(2L);
        when(productos.existsById(2L)).thenReturn(true);
        when(ingredientes.findById(1L)).thenReturn(Optional.of(viejo));
        when(ingredientes.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var result=service.actualizarIngrediente(1L,nuevo);
        assertEquals(Ingrediente.Clasificacion.OUR_SOUR,result.getClasificacion()); assertEquals(2L,result.getProductoId());
    }
}
