package com.crediandes.solicitudes.infrastructure.adapter.in.web;

import java.time.Instant;
import java.util.List;

/**
 * Estructura estandar de error HTTP sin exposicion de trazas internas ni PII.
 */
public record ErrorResponse(
        Instant timestamp, int status, String error, String message, List<String> details) {}
