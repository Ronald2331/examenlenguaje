package edu.uio.clinicaveterinaria.controller;

import edu.uio.clinicaveterinaria.guarderia.service.CanilNoEncontradoException;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeConflictoException;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeNoEncontradoException;
import edu.uio.clinicaveterinaria.dto.ApiError;
import edu.uio.clinicaveterinaria.repository.AccesoDatosException;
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
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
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

    @ExceptionHandler({ConsultaNoEncontradaException.class, HospedajeNoEncontradoException.class, CanilNoEncontradoException.class})
    public ResponseEntity<ApiError> handleNotFound(RuntimeException ex, HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler({ConsultaDuplicadaException.class, HospedajeConflictoException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException ex, HttpServletRequest request) {
        return construir(HttpStatus.CONFLICT, "Conflicto de negocio", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(AccesoDatosException.class)
    public ResponseEntity<ApiError> handleDataAccess(AccesoDatosException ex, HttpServletRequest request) {
        Throwable cause = ex.getCause();
        if (cause instanceof SQLException sqlEx) {
            String state = sqlEx.getSQLState();
            if ("23505".equals(state) || "23514".equals(state) || "23503".equals(state)) {
                return construir(HttpStatus.CONFLICT, "Conflicto de restricción en base de datos",
                        "La operación incumple una restricción de integridad en PostgreSQL.", request, Map.of());
            }
        }
        return construir(HttpStatus.INTERNAL_SERVER_ERROR, "Error de acceso a datos",
                "No se pudo completar la operación en base de datos.", request, Map.of());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
        return construir(HttpStatus.UNAUTHORIZED, "No autorizado", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
        return construir(HttpStatus.FORBIDDEN, "Acceso denegado", ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception ex, HttpServletRequest request) {
        String mensaje;
        if (ex instanceof HttpMessageNotReadableException) {
            mensaje = "El JSON enviado no es válido o tiene un formato de fecha/número incorrecto.";
        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            mensaje = "El parámetro '" + mismatch.getName() + "' tiene un valor inválido.";
        } else {
            mensaje = ex.getMessage();
        }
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
