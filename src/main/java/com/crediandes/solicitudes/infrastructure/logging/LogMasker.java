package com.crediandes.solicitudes.infrastructure.logging;

/**
 * Utilidad para enmascarar datos personales sensibles (PII) antes de registrar eventos en logs.
 */
public final class LogMasker {

    private LogMasker() {}

    public static String enmascararDocumento(String numeroDocumento) {
        if (numeroDocumento == null || numeroDocumento.isBlank()) {
            return "****";
        }
        String limpio = numeroDocumento.trim();
        if (limpio.length() <= 4) {
            return "****";
        }
        return "*".repeat(limpio.length() - 4) + limpio.substring(limpio.length() - 4);
    }
}
