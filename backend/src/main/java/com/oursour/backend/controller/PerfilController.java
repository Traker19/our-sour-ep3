package com.oursour.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/perfil")
public class PerfilController {

    // ENDPOINT PROTEGIDO: REQUIERE TOKEN JWT
    @GetMapping
    public ResponseEntity<Map<String, Object>> obtenerPerfil(
            @AuthenticationPrincipal Jwt jwt) {

        // OBTENER INFORMACIÓN DESDE EL TOKEN VALIDADO
        String correo = jwt.getSubject();
        String nombre = jwt.getClaimAsString("nombre");
        String rol = jwt.getClaimAsString("rol");
        Long usuarioId = jwt.getClaim("usuarioId");

        // CONSTRUIR RESPUESTA
        Map<String, Object> respuesta = Map.of(
                "mensaje", "Acceso autorizado al perfil",
                "id", usuarioId,
                "nombre", nombre,
                "correo", correo,
                "rol", rol
        );

        return ResponseEntity.ok(respuesta);
    }
}