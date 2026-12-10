package com.crediandes.solicitudes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.crediandes.solicitudes.application.service.SolicitudCreditoService;
import com.crediandes.solicitudes.domain.exception.ReglaNegocioException;
import com.crediandes.solicitudes.domain.model.EstadoSolicitud;
import com.crediandes.solicitudes.domain.model.ResultadoBuro;
import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudCommand;
import com.crediandes.solicitudes.domain.port.out.ConsultaBuroPort;
import com.crediandes.solicitudes.domain.port.out.ConsultaListasRestrictivasPort;
import com.crediandes.solicitudes.domain.port.out.SolicitudRepositoryPort;
import com.crediandes.solicitudes.domain.service.CalculadoraCuota;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de aceptacion para los 7 casos oficiales (A - G) y reglas de negocio.
 */
class CasosAceptacionTest {

    private ConsultaListasRestrictivasPort listasPort;
    private ConsultaBuroPort buroPort;
    private SolicitudRepositoryPort repositoryPort;
    private SolicitudCreditoService service;

    @BeforeEach
    void setUp() {
        listasPort = mock(ConsultaListasRestrictivasPort.class);
        buroPort = mock(ConsultaBuroPort.class);
        repositoryPort = mock(SolicitudRepositoryPort.class);
        when(repositoryPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));
        service =
                new SolicitudCreditoService(
                        listasPort, buroPort, repositoryPort, new CalculadoraCuota());
    }

    @Test
    void casoA_aprobadaConBuenPuntajeYCapacidadDePago() {
        when(listasPort.estaReportado(TipoDocumento.CC, "1001001")).thenReturn(false);
        when(buroPort.consultarPuntaje(TipoDocumento.CC, "1001001"))
                .thenReturn(ResultadoBuro.conPuntaje(720));

        SolicitudCredito resultado =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "1001001",
                                new BigDecimal("3000000"),
                                12,
                                new BigDecimal("4500000"),
                                new BigDecimal("1800000")));

        assertNotNull(resultado.getId());
        assertEquals(EstadoSolicitud.APROBADA, resultado.getEstado());
        assertEquals(new BigDecimal("285424"), resultado.getCuotaCalculada());
        verify(repositoryPort).guardar(resultado);
    }

    @Test
    void casoB_rechazadaPorCapacidadConPuntajeAlto() {
        when(listasPort.estaReportado(TipoDocumento.CC, "1001002")).thenReturn(false);
        when(buroPort.consultarPuntaje(TipoDocumento.CC, "1001002"))
                .thenReturn(ResultadoBuro.conPuntaje(800));

        SolicitudCredito resultado =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "1001002",
                                new BigDecimal("15000000"),
                                12,
                                new BigDecimal("3000000"),
                                new BigDecimal("1200000")));

        assertEquals(EstadoSolicitud.RECHAZADA, resultado.getEstado());
        assertEquals(new BigDecimal("1427119"), resultado.getCuotaCalculada());
        assertTrue(resultado.getMotivo().toLowerCase().contains("capacidad"));
    }

    @Test
    void casoC_rechazadaPorCapacidadExcediendoTope540000() {
        when(listasPort.estaReportado(TipoDocumento.CC, "1001003")).thenReturn(false);
        when(buroPort.consultarPuntaje(TipoDocumento.CC, "1001003"))
                .thenReturn(ResultadoBuro.conPuntaje(800));

        SolicitudCredito resultado =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "1001003",
                                new BigDecimal("15000000"),
                                36,
                                new BigDecimal("3000000"),
                                new BigDecimal("1200000")));

        assertEquals(EstadoSolicitud.RECHAZADA, resultado.getEstado());
        assertEquals(new BigDecimal("597985"), resultado.getCuotaCalculada());
        assertTrue(resultado.getMotivo().toLowerCase().contains("capacidad"));
    }

    @Test
    void casoD_enRevisionConPuntajeIntermedio600() {
        when(listasPort.estaReportado(TipoDocumento.CC, "1001004")).thenReturn(false);
        when(buroPort.consultarPuntaje(TipoDocumento.CC, "1001004"))
                .thenReturn(ResultadoBuro.conPuntaje(600));

        SolicitudCredito resultado =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "1001004",
                                new BigDecimal("500000"),
                                6,
                                new BigDecimal("2000000"),
                                new BigDecimal("900000")));

        assertEquals(EstadoSolicitud.EN_REVISION, resultado.getEstado());
        assertEquals(new BigDecimal("89564"), resultado.getCuotaCalculada());
    }

    @Test
    void casoE_rechazadaPorListasRestrictivasSinConsultarBuro() {
        when(listasPort.estaReportado(TipoDocumento.CC, "1001005")).thenReturn(true);

        SolicitudCredito resultado =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "1001005",
                                new BigDecimal("3000000"),
                                12,
                                new BigDecimal("4500000"),
                                new BigDecimal("1800000")));

        assertEquals(EstadoSolicitud.RECHAZADA, resultado.getEstado());
        assertNull(resultado.getCuotaCalculada());
        assertTrue(resultado.getMotivo().toLowerCase().contains("listas"));
        verify(buroPort, never()).consultarPuntaje(any(), any());
    }

    @Test
    void casoF_enRevisionCuandoBuroNoResponde() {
        when(listasPort.estaReportado(TipoDocumento.CC, "1001006")).thenReturn(false);
        when(buroPort.consultarPuntaje(TipoDocumento.CC, "1001006"))
                .thenReturn(ResultadoBuro.noDisponible());

        SolicitudCredito resultado =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "1001006",
                                new BigDecimal("3000000"),
                                12,
                                new BigDecimal("4500000"),
                                new BigDecimal("1800000")));

        assertEquals(EstadoSolicitud.EN_REVISION, resultado.getEstado());
        assertEquals(new BigDecimal("285424"), resultado.getCuotaCalculada());
    }

    @Test
    void casoG_lanzaReglaNegocioCuandoMontoEstaFueraDeRango() {
        ReglaNegocioException ex =
                assertThrows(
                        ReglaNegocioException.class,
                        () ->
                                service.radicar(
                                        new RadicarSolicitudCommand(
                                                TipoDocumento.CC,
                                                "1001007",
                                                new BigDecimal("400000"),
                                                12,
                                                new BigDecimal("4500000"),
                                                new BigDecimal("1800000"))));

        assertTrue(ex.getMessage().toLowerCase().contains("monto"));
        verify(listasPort, never()).estaReportado(any(), any());
        verify(buroPort, never()).consultarPuntaje(any(), any());
        verify(repositoryPort, never()).guardar(any());
    }

    @Test
    void consultarPorIdDelegaAlRepositorio() {
        UUID id = UUID.randomUUID();
        when(repositoryPort.buscarPorId(id)).thenReturn(Optional.empty());
        assertTrue(service.consultarPorId(id).isEmpty());
        verify(repositoryPort).buscarPorId(id);
    }
}
