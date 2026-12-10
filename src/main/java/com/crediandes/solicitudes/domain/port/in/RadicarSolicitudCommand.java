package com.crediandes.solicitudes.domain.port.in;

import com.crediandes.solicitudes.domain.model.TipoDocumento;
import java.math.BigDecimal;

/**
 * Comando de entrada con los datos necesarios para radicar una solicitud de microcredito.
 */
public record RadicarSolicitudCommand(
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        BigDecimal monto,
        int plazoMeses,
        BigDecimal ingresosMensuales,
        BigDecimal egresosMensuales) {}
