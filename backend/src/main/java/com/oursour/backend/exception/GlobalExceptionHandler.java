package com.oursour.backend.exception;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;


@RestControllerAdvice
public class GlobalExceptionHandler {

    // ==========================================
    // ESTRUCTURA DE RESPUESTA DE ERROR
    // ==========================================

    public record ErrorResponse(
            LocalDateTime fecha,
            int estado,
            String error,
            String mensaje,
            String ruta
    ) {}

    // ==========================================
    // DATOS INVALIDOS
    // ==========================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> manejarArgumentoInvalido(
            IllegalArgumentException ex,
            HttpServletRequest request) {

        String mensaje = ex.getMessage() == null
                ? "Los datos enviados no son validos"
                : ex.getMessage();

        HttpStatus estado = mensaje.startsWith("No existe")
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;

        return construirRespuesta(
                estado,
                mensaje,
                request
        );
    }

    // ==========================================
    // JSON INCORRECTO
    // ==========================================

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarJsonInvalido(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "El JSON enviado es incorrecto o contiene valores invalidos",
                request
        );
    }

    // ==========================================
    // METODO HTTP NO PERMITIDO
    // ==========================================

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarMetodoNoPermitido(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.METHOD_NOT_ALLOWED,
                "El metodo HTTP no esta permitido para esta ruta",
                request
        );
    }

    // ==========================================
    // RECURSO INEXISTENTE
    // ==========================================

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> manejarRecursoNoEncontrado(
            NoResourceFoundException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "No se encontro el recurso solicitado",
                request
        );
    }

    // ==========================================
    // ERROR DE INTEGRIDAD DE BASE DE DATOS
    // ==========================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridad(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "La operacion no se pudo completar por una restriccion de datos",
                request
        );
    }

    // ==========================================
    // ERROR GENERAL DEL SERVIDOR
    // ==========================================

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> manejarEstado(org.springframework.web.server.ResponseStatusException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), request);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> manejarAcceso(Exception ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.FORBIDDEN, "No tienes permiso para esta operacion", request);
    }

    @ExceptionHandler({org.springframework.dao.PessimisticLockingFailureException.class,
            org.springframework.dao.OptimisticLockingFailureException.class})
    public ResponseEntity<ErrorResponse> manejarBloqueo(Exception ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.CONFLICT, "Conflicto concurrente; revisa el estado antes de reintentar", request);
    }

    @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            jakarta.validation.ConstraintViolationException.class})
    public ResponseEntity<ErrorResponse> manejarValidacion(Exception ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, "Revisa los campos obligatorios y sus formatos", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorGeneral(
            Exception ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrio un error interno en el servidor",
                request
        );
    }

    // ==========================================
    // CONSTRUIR RESPUESTA
    // ==========================================

    private ResponseEntity<ErrorResponse> construirRespuesta(
            HttpStatus estado,
            String mensaje,
            HttpServletRequest request) {

        ErrorResponse respuesta = new ErrorResponse(
                LocalDateTime.now(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(estado)
                .body(respuesta);
    }
}