package com.crediandes.solicitudes.infrastructure.adapter.in.web;

import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/**
 * DTO de entrada HTTP para radicar una solicitud de microcredito.
 * Aplica validacion de forma (Capa 1) sin reglas de negocio.
 */
public record SolicitudRequest(
        @NotNull(message = "tipoDocumento es obligatorio") TipoDocumento tipoDocumento,
        @NotBlank(message = "numeroDocumento es obligatorio")
                @Pattern(
                        regexp = "^[A-Za-z0-9]{4,20}$",
                        message = "numeroDocumento debe tener entre 4 y 20 caracteres alfanumericos")
                String numeroDocumento,
        @NotNull(message = "monto es obligatorio")
                @DecimalMin(value = "1", message = "monto debe ser mayor a cero")
                BigDecimal monto,
        @NotNull(message = "plazoMeses es obligatorio")
                @Min(value = 1, message = "plazoMeses debe ser mayor a cero")
                Integer plazoMeses,
        @NotNull(message = "ingresosMensuales es obligatorio")
                @DecimalMin(value = "0", message = "ingresosMensuales no puede ser negativo")
                BigDecimal ingresosMensuales,
        @NotNull(message = "egresosMensuales es obligatorio")
                @DecimalMin(value = "0", message = "egresosMensuales no puede ser negativo")
                BigDecimal egresosMensuales) {

    public RadicarSolicitudCommand toCommand() {
        return new RadicarSolicitudCommand(
                tipoDocumento,
                numeroDocumento.trim(),
                monto,
                plazoMeses,
                ingresosMensuales,
                egresosMensuales);
    }
}
