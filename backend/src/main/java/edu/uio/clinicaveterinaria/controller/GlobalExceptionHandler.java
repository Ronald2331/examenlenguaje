package edu.uio.clinicaveterinaria.controller;

import edu.uio.clinicaveterinaria.dto.ApiError;
import edu.uio.clinicaveterinaria.service.ConsultaDuplicadaException;
import edu.uio.clinicaveterinaria.service.ConsultaNoEncontradaException;
import edu.uio.clinicaveterinaria.service.ForbiddenException;
import edu.uio.clinicaveterinaria.service.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Manejo global de errores REST devolviendo siempre el DTO ApiError estándar. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(err.getField(), err.getDefaultMessage());
        }
        return construir(HttpStatus.BAD_REQUEST, "Error de validación",
                "Revise los campos marcados con error en el formulario.", request, campos);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> {
            String path = v.getPropertyPath().toString();
            String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            campos.putIfAbsent(field, v.getMessage());
        });
        return construir(HttpStatus.BAD_REQUEST, "Error de validación",
                "Revise los campos con error.", request, campos);
    }

    @ExceptionHandler(ConsultaNoEncontradaException.class)
    public ResponseEntity<ApiError> handleNotFound(ConsultaNoEncontradaException ex, HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ConsultaDuplicadaException.class)
    public ResponseEntity<ApiError> handleConflict(ConsultaDuplicadaException ex, HttpServletRequest request) {
        return construir(HttpStatus.CONFLICT, "Conflicto de duplicidad", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
        return construir(HttpStatus.UNAUTHORIZED, "No autorizado", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
        return construir(HttpStatus.FORBIDDEN, "Acceso denegado", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception ex, HttpServletRequest request) {
        String mensaje = ex instanceof HttpMessageNotReadableException
                ? "El JSON enviado no es válido."
                : ex.getMessage();
        return construir(HttpStatus.BAD_REQUEST, "Solicitud inválida", mensaje, request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneral(Exception ex, HttpServletRequest request) {
        return construir(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Error interno del servidor.", request, Map.of());
    }

    private ResponseEntity<ApiError> construir(
            HttpStatus status,
            String error,
            String mensaje,
            HttpServletRequest request,
            Map<String, String> campos) {
        ApiError body = new ApiError(
                LocalDateTime.now(),
                status.value(),
                error,
                mensaje,
                request.getRequestURI(),
                campos);
        return ResponseEntity.status(status).body(body);
    }
}
