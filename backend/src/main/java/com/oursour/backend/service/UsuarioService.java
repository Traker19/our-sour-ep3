package com.oursour.backend.service;

import com.oursour.backend.model.Usuario;
import com.oursour.backend.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    // INYECCIÓN DE DEPENDENCIAS
    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // REGISTRAR UN NUEVO CLIENTE
    public Usuario registrarUsuario(
            String nombre,
            String correo,
            String password) {

        // VALIDAR LOS DATOS RECIBIDOS
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre es obligatorio"
            );
        }

        if (correo == null || correo.isBlank()) {
            throw new IllegalArgumentException(
                    "El correo es obligatorio"
            );
        }

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 8 caracteres"
            );
        }

        // NORMALIZAR EL CORREO
        String correoNormalizado =
                correo.trim().toLowerCase(Locale.ROOT);

        // VERIFICAR SI EL CORREO YA EXISTE
        if (usuarioRepository.existsByCorreo(correoNormalizado)) {
            throw new IllegalArgumentException(
                    "El correo ya está registrado"
            );
        }

        // CREAR EL USUARIO
        Usuario usuario = new Usuario();

        usuario.setNombre(nombre.trim());
        usuario.setCorreo(correoNormalizado);

        // PROTEGER LA CONTRASEÑA CON BCRYPT
        usuario.setPassword(
                passwordEncoder.encode(password)
        );

        // ASIGNAR EL ROL CLIENTE
        usuario.setRol(Usuario.Rol.CLIENTE);

        // GUARDAR EN MYSQL
        return usuarioRepository.save(usuario);
    }

    // VALIDAR INICIO DE SESIÓN
    public Usuario iniciarSesion(
            String correo,
            String password) {

        // VALIDAR CAMPOS
        if (correo == null || correo.isBlank()
                || password == null || password.isBlank()) {

            throw new IllegalArgumentException(
                    "Correo o contraseña incorrectos"
            );
        }

        // NORMALIZAR CORREO
        String correoNormalizado =
                correo.trim().toLowerCase(Locale.ROOT);

        // BUSCAR USUARIO EN MYSQL
        Usuario usuario = usuarioRepository
                .findByCorreo(correoNormalizado)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Correo o contraseña incorrectos"
                    )
                );

        // COMPARAR CONTRASEÑA CON EL HASH BCRYPT
        boolean passwordCorrecta = passwordEncoder.matches(
                password,
                usuario.getPassword()
        );

        if (!passwordCorrecta) {
            throw new IllegalArgumentException(
                    "Correo o contraseña incorrectos"
            );
        }

        // DEVOLVER USUARIO AUTENTICADO
        return usuario;
    }
}