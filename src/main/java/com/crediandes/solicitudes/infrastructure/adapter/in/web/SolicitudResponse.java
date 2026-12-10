package com.crediandes.solicitudes.infrastructure.adapter.in.web;

import com.crediandes.solicitudes.domain.model.EstadoSolicitud;
import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO de salida HTTP que omite datos personales sensibles del solicitante.
 */
public record SolicitudResponse(
        UUID id,
        EstadoSolicitud estado,
        BigDecimal cuotaCalculada,
        String motivo,
        Instant fechaCreacion) {

    public static SolicitudResponse fromDomain(SolicitudCredito solicitud) {
        return new SolicitudResponse(
                solicitud.getId(),
                solicitud.getEstado(),
                solicitud.getCuotaCalculada(),
                solicitud.getMotivo(),
                solicitud.getFechaCreacion());
    }
}
