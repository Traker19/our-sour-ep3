package com.oursour.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth

                // ==========================================
                // 1. ESTADO DEL BACKEND
                // ==========================================

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/estado"
                ).permitAll()


                // ==========================================
                // 2. AUTENTICACION
                // ==========================================

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/registro",
                    "/api/auth/login"
                ).permitAll()


                // ==========================================
                // 3. INGREDIENTES
                // ==========================================

                // SOLO ADMIN PUEDE REGISTRAR
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/ingredientes",
                    "/api/ingredientes/"
                ).hasRole("ADMIN")

                // SOLO ADMIN PUEDE ACTUALIZAR
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/ingredientes/**"
                ).hasRole("ADMIN")

                // SOLO ADMIN PUEDE ELIMINAR
                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/ingredientes/**"
                ).hasRole("ADMIN")

                // CLIENTE Y ADMIN PUEDEN CONSULTAR
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/ingredientes",
                    "/api/ingredientes/**"
                ).hasAnyRole("CLIENTE", "ADMIN")


                // ==========================================
                // 4. RELACION RECETAS - INGREDIENTES
                // ==========================================

                // SOLO ADMIN PUEDE AGREGAR INGREDIENTES
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/recetas/*/ingredientes"
                ).hasRole("ADMIN")

                // CLIENTE Y ADMIN PUEDEN CONSULTAR
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/recetas/*/ingredientes"
                ).hasAnyRole("CLIENTE", "ADMIN")


                // ==========================================
                // 5. RECETAS
                // ==========================================

                // SOLO ADMIN PUEDE REGISTRAR
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/recetas",
                    "/api/recetas/"
                ).hasRole("ADMIN")

                // SOLO ADMIN PUEDE ACTUALIZAR
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/recetas/**"
                ).hasRole("ADMIN")

                // SOLO ADMIN PUEDE ELIMINAR
                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/recetas/**"
                ).hasRole("ADMIN")

                // CLIENTE Y ADMIN PUEDEN CONSULTAR
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/recetas",
                    "/api/recetas/**"
                ).hasAnyRole("CLIENTE", "ADMIN")


                // ==========================================
                // 6. MOTOR DE RECOMENDACIONES
                // ==========================================

                // CLIENTE Y ADMIN PUEDEN SOLICITAR
                // RECOMENDACIONES SEGUN INGREDIENTES
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/recomendaciones",
                    "/api/recomendaciones/"
                ).hasAnyRole("CLIENTE", "ADMIN")


                // ==========================================
                // 7. PANEL ADMINISTRATIVO
                // ==========================================

                .requestMatchers(
                    "/api/admin/**"
                ).hasRole("ADMIN")


                // ==========================================
                // 8. DEMAS ENDPOINTS
                // ==========================================

                .anyRequest().authenticated()
            )

            // ==========================================
            // 9. AUTENTICACION MEDIANTE JWT
            // ==========================================

            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter()
                    )
                )
            );

        return http.build();
    }


    // ==========================================
    // 10. CONVERTIR ROL DEL JWT A AUTORIDAD
    // ==========================================

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            String rol = jwt.getClaimAsString("rol");

            if (rol == null ||
                    (!rol.equals("CLIENTE") &&
                     !rol.equals("ADMIN"))) {

                return List.of();
            }

            return List.of(
                new SimpleGrantedAuthority("ROLE_" + rol)
            );
        });

        return converter;
    }


    // ==========================================
    // 11. CIFRADO DE CONTRASEÑAS
    // ==========================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }
}