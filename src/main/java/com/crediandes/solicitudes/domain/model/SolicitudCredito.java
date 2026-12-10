package com.crediandes.solicitudes.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidad raiz del dominio que representa una solicitud de microcredito.
 */
public class SolicitudCredito {

    private final UUID id;
    private final TipoDocumento tipoDocumento;
    private final String numeroDocumento;
    private final BigDecimal monto;
    private final int plazoMeses;
    private final BigDecimal ingresosMensuales;
    private final BigDecimal egresosMensuales;
    private final BigDecimal cuotaCalculada;
    private final EstadoSolicitud estado;
    private final String motivo;
    private final Instant fechaCreacion;

    public SolicitudCredito(
            UUID id,
            TipoDocumento tipoDocumento,
            String numeroDocumento,
            BigDecimal monto,
            int plazoMeses,
            BigDecimal ingresosMensuales,
            BigDecimal egresosMensuales,
            BigDecimal cuotaCalculada,
            EstadoSolicitud estado,
            String motivo,
            Instant fechaCreacion) {
        this.id = Objects.requireNonNull(id, "id es obligatorio");
        this.tipoDocumento = Objects.requireNonNull(tipoDocumento, "tipoDocumento es obligatorio");
        this.numeroDocumento = Objects.requireNonNull(numeroDocumento, "numeroDocumento es obligatorio");
        this.monto = Objects.requireNonNull(monto, "monto es obligatorio");
        this.plazoMeses = plazoMeses;
        this.ingresosMensuales = Objects.requireNonNull(ingresosMensuales, "ingresosMensuales es obligatorio");
        this.egresosMensuales = Objects.requireNonNull(egresosMensuales, "egresosMensuales es obligatorio");
        this.cuotaCalculada = cuotaCalculada;
        this.estado = Objects.requireNonNull(estado, "estado es obligatorio");
        this.motivo = Objects.requireNonNull(motivo, "motivo es obligatorio");
        this.fechaCreacion = Objects.requireNonNull(fechaCreacion, "fechaCreacion es obligatorio");
    }

    public static SolicitudCredito nueva(
            TipoDocumento tipoDocumento,
            String numeroDocumento,
            BigDecimal monto,
            int plazoMeses,
            BigDecimal ingresosMensuales,
            BigDecimal egresosMensuales,
            BigDecimal cuotaCalculada,
            EstadoSolicitud estado,
            String motivo) {
        return new SolicitudCredito(
                UUID.randomUUID(),
                tipoDocumento,
                numeroDocumento,
                monto,
                plazoMeses,
                ingresosMensuales,
                egresosMensuales,
                cuotaCalculada,
                estado,
                motivo,
                Instant.now());
    }

    public UUID getId() {
        return id;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public int getPlazoMeses() {
        return plazoMeses;
    }

    public BigDecimal getIngresosMensuales() {
        return ingresosMensuales;
    }

    public BigDecimal getEgresosMensuales() {
        return egresosMensuales;
    }

    public BigDecimal getCuotaCalculada() {
        return cuotaCalculada;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }
}
