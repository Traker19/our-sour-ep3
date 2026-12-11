package com.oursour.backend.controller;

import com.oursour.backend.dto.LoginRequest;
import com.oursour.backend.dto.RegistroRequest;
import com.oursour.backend.model.Usuario;
import com.oursour.backend.security.JwtService;
import com.oursour.backend.service.UsuarioService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final JwtService jwtService;

    // INYECCIÓN DE DEPENDENCIAS
    public AuthController(
            UsuarioService usuarioService,
            JwtService jwtService) {

        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
    }

    // REGISTRAR UN NUEVO CLIENTE
    @PostMapping("/registro")
    public ResponseEntity<Map<String, Object>> registrar(
            @Valid @RequestBody RegistroRequest request) {

        Usuario usuario = usuarioService.registrarUsuario(
                request.getNombre(),
                request.getCorreo(),
                request.getPassword()
        );

        // RESPUESTA SIN EXPONER LA CONTRASEÑA
        Map<String, Object> respuesta = Map.of(
                "mensaje", "Usuario registrado correctamente",
                "id", usuario.getId(),
                "nombre", usuario.getNombre(),
                "correo", usuario.getCorreo(),
                "rol", usuario.getRol().name()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(respuesta);
    }

    // INICIAR SESIÓN Y GENERAR JWT
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @Valid @RequestBody LoginRequest request) {

        // VALIDAR CORREO Y CONTRASEÑA
        Usuario usuario = usuarioService.iniciarSesion(
                request.getCorreo(),
                request.getPassword()
        );

        // GENERAR TOKEN JWT
        String token = jwtService.generarToken(usuario);

        // DEVOLVER INFORMACIÓN DEL USUARIO Y TOKEN
        Map<String, Object> respuesta = Map.of(
                "mensaje", "Inicio de sesión correcto",
                "token", token,
                "tipo", "Bearer",
                "id", usuario.getId(),
                "nombre", usuario.getNombre(),
                "correo", usuario.getCorreo(),
                "rol", usuario.getRol().name()
        );

        return ResponseEntity.ok(respuesta);
    }

    // MANEJAR ERRORES DE REGISTRO Y LOGIN
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarError(
            IllegalArgumentException ex) {

        if ("Correo o contraseña incorrectos".equals(ex.getMessage())) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", ex.getMessage()));
        }

        return ResponseEntity
                .badRequest()
                .body(Map.of("error", ex.getMessage()));
    }
}