package com.oursour.backend.config;

import com.oursour.backend.model.*;
import com.oursour.backend.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import javax.sql.DataSource;
import java.math.BigDecimal;

@Component
@Profile("demo")
public class DemoDataInitializer implements CommandLineRunner {
    private final DataSource dataSource;
    private final UsuarioRepository usuarios;
    private final ProductoRepository productos;
    private final IngredienteRepository ingredientes;
    private final RecetaRepository recetas;
    private final RecetaIngredienteRepository relaciones;
    private final PasswordEncoder encoder;
    public DemoDataInitializer(DataSource dataSource, UsuarioRepository usuarios, ProductoRepository productos,
            IngredienteRepository ingredientes, RecetaRepository recetas, RecetaIngredienteRepository relaciones, PasswordEncoder encoder) {
        this.dataSource=dataSource; this.usuarios=usuarios; this.productos=productos; this.ingredientes=ingredientes;
        this.recetas=recetas; this.relaciones=relaciones; this.encoder=encoder;
    }
    @Override @Transactional
    public void run(String... args) throws Exception {
        try (var connection=dataSource.getConnection()) {
            if (!"oursour_ep3_demo".equals(connection.getCatalog())) throw new IllegalStateException("Perfil demo permitido solo en schema oursour_ep3_demo");
        }
        if (!usuarios.existsByCorreo("demo.cliente@example.test")) usuarios.save(new Usuario("Cliente Ficticio", "demo.cliente@example.test", encoder.encode("DemoCliente2026!"), Usuario.Rol.CLIENTE));
        if (!usuarios.existsByCorreo("demo.admin@example.test")) usuarios.save(new Usuario("Admin Ficticio", "demo.admin@example.test", encoder.encode("DemoAdmin2026!"), Usuario.Rol.ADMIN));
        // Idempotent: never overwrite existing inventory or reset orders on restart.
        if (productos.count()>0 || ingredientes.count()>0 || recetas.count()>0) return;
        Producto base=producto("Base citrica Our Sour SIN ALCOHOL", "Base ficticia para limonadas, 0% alcohol", "10000");
        Producto jugo=producto("Jugo de frutos SIN ALCOHOL", "Jugo ficticio de fruta, 0% alcohol", "12000");
        Producto jarabe=producto("Jarabe de granadina SIN ALCOHOL", "Jarabe ficticio sin alcohol", "7000");
        Ingrediente a=ingrediente("Base citrica SIN ALCOHOL", Ingrediente.Clasificacion.OUR_SOUR,base.getId());
        Ingrediente b=ingrediente("Limon",Ingrediente.Clasificacion.FRUTA,null);
        Ingrediente c=ingrediente("Frutilla",Ingrediente.Clasificacion.FRUTA,null);
        Ingrediente d=ingrediente("Jugo de frutos SIN ALCOHOL",Ingrediente.Clasificacion.JUGO,jugo.getId());
        Ingrediente e=ingrediente("Agua con gas",Ingrediente.Clasificacion.MIXER,null);
        Ingrediente f=ingrediente("Granadina SIN ALCOHOL",Ingrediente.Clasificacion.OTRO,jarabe.getId());
        Receta r=receta("Limonada burbujeante SIN ALCOHOL", "Mezclar la base citrica y el limon. Agregar agua con gas. Servir frio.");
        relacion(r,a,100.0,"ml"); relacion(r,b,1.0,"unidad"); relacion(r,e,150.0,"ml");
        Receta s=receta("Frutos refrescantes SIN ALCOHOL", "Lavar y cortar las frutillas. Mezclar con jugo y agua con gas. Servir frio.");
        relacion(s,c,80.0,"g"); relacion(s,d,120.0,"ml"); relacion(s,e,100.0,"ml");
        Receta t=receta("Citrico granadina SIN ALCOHOL", "Mezclar base citrica y granadina. Completar con agua con gas y servir frio.");
        relacion(t,a,100.0,"ml"); relacion(t,f,20.0,"ml"); relacion(t,e,150.0,"ml");
    }
    private Producto producto(String nombre,String descripcion,String precio) {
        Producto p=new Producto(); p.setNombre(nombre); p.setDescripcion(descripcion); p.setPrecio(new BigDecimal(precio)); p.setStock(100); return productos.save(p);
    }
    private Ingrediente ingrediente(String nombre,Ingrediente.Clasificacion tipo,Long productoId) {
        Ingrediente i=new Ingrediente(nombre,"Dato ficticio demo",true); i.setClasificacion(tipo); i.setProductoId(productoId); return ingredientes.save(i);
    }
    private Receta receta(String nombre,String pasos) {
        Receta r=new Receta(); r.setNombre(nombre); r.setDescripcion("Mocktail ficticio, sin alcohol"); r.setInstrucciones(pasos); r.setTiempoPreparacion(5); return recetas.save(r);
    }
    private void relacion(Receta r,Ingrediente i,Double cantidad,String unidad) {
        RecetaIngrediente x=new RecetaIngrediente(); x.setReceta(r); x.setIngrediente(i); x.setCantidad(cantidad); x.setUnidadMedida(unidad); relaciones.save(x);
    }
}
