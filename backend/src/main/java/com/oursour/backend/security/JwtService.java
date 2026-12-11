package com.oursour.backend.security;

import com.oursour.backend.model.Usuario;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;

    // INYECCIÓN DE DEPENDENCIAS
    public JwtService(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    // GENERAR TOKEN JWT PARA UN USUARIO
    public String generarToken(Usuario usuario) {

        // FECHA Y HORA ACTUAL
        Instant ahora = Instant.now();

        // FECHA DE EXPIRACIÓN: 2 HORAS
        Instant expiracion = ahora.plus(2, ChronoUnit.HOURS);

        // INFORMACIÓN QUE CONTENDRÁ EL TOKEN
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("oursour-backend")
                .issuedAt(ahora)
                .expiresAt(expiracion)
                .subject(usuario.getCorreo())
                .claim("usuarioId", usuario.getId())
                .claim("nombre", usuario.getNombre())
                .claim("rol", usuario.getRol().name())
                .build();

        // ALGORITMO DE FIRMA HS256
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256)
                .build();

        // GENERAR Y FIRMAR EL TOKEN
        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}