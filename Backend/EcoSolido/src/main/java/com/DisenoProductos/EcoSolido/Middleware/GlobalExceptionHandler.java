package com.DisenoProductos.EcoSolido.Middleware;

import com.DisenoProductos.EcoSolido.Services.HuggingFaceException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationsErrors(MethodArgumentNotValidException ex){
        String mensaje = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("Error de validación");
        return ResponseEntity.badRequest().body(mensaje);
    }
    @ExceptionHandler(HuggingFaceException.class)
    public ResponseEntity<?> handleIAError(HuggingFaceException ex) {
        return ResponseEntity.status(503)
                .body(Map.of(
                    "error", "Error de IA",
                    "message", ex.getMessage() != null ? ex.getMessage() : 
                        "Lo siento, no pude ver muy bien las fotos. ¿Podrías volver a intentarlo?"
                ));
    }
    
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<?> handleIllegalStateError(IllegalStateException ex) {
        return ResponseEntity.status(500)
                .body(Map.of(
                    "error", "Error del servicio",
                    "message", ex.getMessage() != null ? ex.getMessage() : "Ocurrió un error inesperado."
                ));
    }
    
    @ExceptionHandler(com.DisenoProductos.EcoSolido.Services.ReporteInvalidoException.class)
    public ResponseEntity<?> handleReporteInvalido(com.DisenoProductos.EcoSolido.Services.ReporteInvalidoException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of(
                    "error", "Datos inválidos",
                    "message", ex.getMessage()
                ));
    }

    // JSON mal formado o valor que no existe en un enum (ej.: tipoResiduo = "ASERRIN")
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<?> handleJsonInvalido(org.springframework.http.converter.HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of(
                    "error", "Datos inválidos",
                    "message", "Alguno de los datos enviados no es válido. Revise el formulario."
                ));
    }

    @ExceptionHandler(com.DisenoProductos.EcoSolido.Services.DuplicateIncidentException.class)
    public ResponseEntity<?> handleDuplicateIncidentError(com.DisenoProductos.EcoSolido.Services.DuplicateIncidentException ex) {
        return ResponseEntity.status(409)
                .body(Map.of(
                    "error", "Conflicto",
                    "message", ex.getMessage()
                ));
    }
    
    @ExceptionHandler(com.DisenoProductos.EcoSolido.Services.AccesoDenegadoException.class)
    public ResponseEntity<?> handleAccesoDenegado(com.DisenoProductos.EcoSolido.Services.AccesoDenegadoException ex) {
        return ResponseEntity.status(403)
                .body(Map.of("error", "Acceso denegado", "message", ex.getMessage()));
    }

    @ExceptionHandler(com.DisenoProductos.EcoSolido.Services.ReporteNoEncontradoException.class)
    public ResponseEntity<?> handleReporteNoEncontrado(com.DisenoProductos.EcoSolido.Services.ReporteNoEncontradoException ex) {
        return ResponseEntity.status(404)
                .body(Map.of("error", "No encontrado", "message", ex.getMessage()));
    }

    // Cambio de estado que no sigue el flujo (ej.: de PENDIENTE directo a VALIDADO)
    @ExceptionHandler(com.DisenoProductos.EcoSolido.Services.EstadoReporteException.class)
    public ResponseEntity<?> handleEstadoReporte(com.DisenoProductos.EcoSolido.Services.EstadoReporteException ex) {
        return ResponseEntity.status(409)
                .body(Map.of("error", "Conflicto", "message", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGenericError(Exception ex) {
        return ResponseEntity.internalServerError()
                .body(Map.of(
                    "error", "Error interno",
                    "message", ex.getMessage() != null ? ex.getMessage() : "Ocurrió un error inesperado."
                ));
    }
}
