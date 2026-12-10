package com.crediandes.solicitudes.domain.exception;

/**
 * Excepcion lanzada cuando una solicitud viola una regla de negocio del dominio.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String message) {
        super(message);
    }
}
