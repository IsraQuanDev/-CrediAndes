package com.crediandes.solicitudes.infrastructure.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.crediandes.solicitudes.domain.model.EstadoSolicitud;
import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.model.TipoDocumento;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Prueba de integracion del adaptador de persistencia JPA + Flyway.
 */
@DataJpaTest
@Import(SolicitudPersistenceAdapter.class)
@ActiveProfiles("test")
class SolicitudPersistenceAdapterIT {

    @Autowired private SolicitudPersistenceAdapter adapter;

    @Test
    void guardaYRecuperaSolicitudConTodosSusCampos() {
        UUID id = UUID.randomUUID();
        SolicitudCredito solicitud =
                new SolicitudCredito(
                        id,
                        TipoDocumento.CC,
                        "100200300",
                        new BigDecimal("3000000.00"),
                        12,
                        new BigDecimal("4500000.00"),
                        new BigDecimal("1800000.00"),
                        new BigDecimal("285424.00"),
                        EstadoSolicitud.APROBADA,
                        "Solicitud aprobada",
                        Instant.now());

        adapter.guardar(solicitud);
        Optional<SolicitudCredito> encontrada = adapter.buscarPorId(id);

        assertTrue(encontrada.isPresent());
        assertEquals(id, encontrada.get().getId());
        assertEquals(EstadoSolicitud.APROBADA, encontrada.get().getEstado());
        assertEquals(0, new BigDecimal("285424").compareTo(encontrada.get().getCuotaCalculada()));
    }
}
