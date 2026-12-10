package com.crediandes.solicitudes.infrastructure.adapter.out.persistence;

import com.crediandes.solicitudes.domain.model.EstadoSolicitud;
import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.model.TipoDocumento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entidad JPA para persistencia de solicitudes de microcredito en PostgreSQL.
 */
@Entity
@Table(name = "solicitudes_credito")
public class SolicitudJpaEntity {

    @Id private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 20)
    private TipoDocumento tipoDocumento;

    @Column(name = "numero_documento", nullable = false, length = 30)
    private String numeroDocumento;

    @Column(name = "monto", nullable = false, precision = 15, scale = 2)
    private BigDecimal monto;

    @Column(name = "plazo_meses", nullable = false)
    private int plazoMeses;

    @Column(name = "ingresos_mensuales", nullable = false, precision = 15, scale = 2)
    private BigDecimal ingresosMensuales;

    @Column(name = "egresos_mensuales", nullable = false, precision = 15, scale = 2)
    private BigDecimal egresosMensuales;

    @Column(name = "cuota_calculada", precision = 15, scale = 2)
    private BigDecimal cuotaCalculada;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(name = "motivo", nullable = false, length = 255)
    private String motivo;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    protected SolicitudJpaEntity() {}

    public static SolicitudJpaEntity fromDomain(SolicitudCredito s) {
        SolicitudJpaEntity entity = new SolicitudJpaEntity();
        entity.id = s.getId();
        entity.tipoDocumento = s.getTipoDocumento();
        entity.numeroDocumento = s.getNumeroDocumento();
        entity.monto = s.getMonto();
        entity.plazoMeses = s.getPlazoMeses();
        entity.ingresosMensuales = s.getIngresosMensuales();
        entity.egresosMensuales = s.getEgresosMensuales();
        entity.cuotaCalculada = s.getCuotaCalculada();
        entity.estado = s.getEstado();
        entity.motivo = s.getMotivo();
        entity.fechaCreacion = s.getFechaCreacion();
        return entity;
    }

    public SolicitudCredito toDomain() {
        return new SolicitudCredito(
                id,
                tipoDocumento,
                numeroDocumento,
                monto,
                plazoMeses,
                ingresosMensuales,
                egresosMensuales,
                cuotaCalculada,
                estado,
                motivo,
                fechaCreacion);
    }
}
