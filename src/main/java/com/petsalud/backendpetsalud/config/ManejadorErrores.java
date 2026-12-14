package com.petsalud.backendpetsalud.config;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ManejadorErrores {

    // Atajo de errores no definidos
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarError(IllegalArgumentException e) {
        String mensaje = String.valueOf(e.getMessage());
        HttpStatus estado = HttpStatus.BAD_REQUEST;
        if (mensaje.contains("no encontrad")) {
            estado = HttpStatus.NOT_FOUND;
        }
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }
}