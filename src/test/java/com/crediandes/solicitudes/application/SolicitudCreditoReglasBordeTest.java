package com.crediandes.solicitudes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de frontera para reglas de negocio y eliminacion de mutantes en dominio y aplicacion.
 */
class SolicitudCreditoReglasBordeTest {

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
        when(listasPort.estaReportado(any(), any())).thenReturn(false);
        service =
                new SolicitudCreditoService(
                        listasPort, buroPort, repositoryPort, new CalculadoraCuota());
    }

    @Test
    void aceptaMontoEnLimitesExactos500MilY20Millones() {
        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(700));

        SolicitudCredito min =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "2001",
                                new BigDecimal("500000"),
                                6,
                                new BigDecimal("2000000"),
                                new BigDecimal("500000")));
        assertEquals(EstadoSolicitud.APROBADA, min.getEstado());
        assertEquals(TipoDocumento.CC, min.getTipoDocumento());
        assertEquals("2001", min.getNumeroDocumento());
        assertEquals(new BigDecimal("500000"), min.getMonto());
        assertEquals(6, min.getPlazoMeses());
        assertEquals(new BigDecimal("2000000"), min.getIngresosMensuales());
        assertEquals(new BigDecimal("500000"), min.getEgresosMensuales());
        assertNotNull(min.getFechaCreacion());

        SolicitudCredito max =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.NIT,
                                "900123456",
                                new BigDecimal("20000000"),
                                36,
                                new BigDecimal("10000000"),
                                new BigDecimal("1000000")));
        assertEquals(EstadoSolicitud.APROBADA, max.getEstado());
    }

    @Test
    void rechazaPorReglaNegocioCuandoMontoSupera20MillonesOPlazoFueraDeRango() {
        assertThrows(
                ReglaNegocioException.class,
                () ->
                        service.radicar(
                                new RadicarSolicitudCommand(
                                        TipoDocumento.CC,
                                        "2002",
                                        new BigDecimal("20000001"),
                                        12,
                                        new BigDecimal("5000000"),
                                        new BigDecimal("1000000"))));

        assertThrows(
                ReglaNegocioException.class,
                () ->
                        service.radicar(
                                new RadicarSolicitudCommand(
                                        TipoDocumento.CC,
                                        "2003",
                                        new BigDecimal("1000000"),
                                        5,
                                        new BigDecimal("5000000"),
                                        new BigDecimal("1000000"))));

        assertThrows(
                ReglaNegocioException.class,
                () ->
                        service.radicar(
                                new RadicarSolicitudCommand(
                                        TipoDocumento.CC,
                                        "2004",
                                        new BigDecimal("1000000"),
                                        37,
                                        new BigDecimal("5000000"),
                                        new BigDecimal("1000000"))));

        assertThrows(
                ReglaNegocioException.class,
                () ->
                        service.radicar(
                                new RadicarSolicitudCommand(
                                        TipoDocumento.CC,
                                        "2005",
                                        new BigDecimal("1000000"),
                                        12,
                                        new BigDecimal("-1"),
                                        new BigDecimal("0"))));

        assertThrows(
                ReglaNegocioException.class,
                () ->
                        service.radicar(
                                new RadicarSolicitudCommand(
                                        TipoDocumento.CC,
                                        "2006",
                                        new BigDecimal("1000000"),
                                        12,
                                        new BigDecimal("1000000"),
                                        new BigDecimal("-1"))));
    }

    @Test
    void evaluaFronterasDePuntaje499_500_650_651() {
        RadicarSolicitudCommand cmd =
                new RadicarSolicitudCommand(
                        TipoDocumento.CE,
                        "3001",
                        new BigDecimal("500000"),
                        6,
                        new BigDecimal("3000000"),
                        new BigDecimal("500000"));

        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(499));
        SolicitudCredito r499 = service.radicar(cmd);
        assertEquals(EstadoSolicitud.RECHAZADA, r499.getEstado());
        assertTrue(r499.getMotivo().contains("500"));

        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(500));
        assertEquals(EstadoSolicitud.EN_REVISION, service.radicar(cmd).getEstado());

        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(650));
        assertEquals(EstadoSolicitud.EN_REVISION, service.radicar(cmd).getEstado());

        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(651));
        assertEquals(EstadoSolicitud.APROBADA, service.radicar(cmd).getEstado());
    }

    @Test
    void apruebaCuandoCuotaEsExactamenteIgualAlTopeCapacidad() {
        // Caso D tiene cuota 89564. Para tope exacto 89564: 89564 / 0.30 = 298546.666... -> probamos
        // con cuota 597985? Mejor ingresos - egresos = 298550 -> 30% = 89565; o ingresos = 1000000, egresos = 701453.3333 ->
        // Verificamos con tope exacto usando 500000 / 6 (cuota 89564) e ingresos=298547, egresos=0 -> tope=89564.10
        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(700));
        SolicitudCredito exacta =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.PASAPORTE,
                                "P123",
                                new BigDecimal("500000"),
                                6,
                                new BigDecimal("298546.6667"),
                                BigDecimal.ZERO));
        assertEquals(EstadoSolicitud.APROBADA, exacta.getEstado());
    }

    @Test
    void rechazaCuandoIngresosSonMenoresOIgualesAEgresosYAceptaResultadoBuroNuloEnRevision() {
        when(buroPort.consultarPuntaje(any(), any())).thenReturn(ResultadoBuro.conPuntaje(800));
        SolicitudCredito sinExcedente =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "4001",
                                new BigDecimal("500000"),
                                6,
                                new BigDecimal("1000000"),
                                new BigDecimal("1000000")));
        assertEquals(EstadoSolicitud.RECHAZADA, sinExcedente.getEstado());

        when(buroPort.consultarPuntaje(any(), any())).thenReturn(null);
        SolicitudCredito buroNulo =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "4002",
                                new BigDecimal("500000"),
                                6,
                                new BigDecimal("2000000"),
                                new BigDecimal("500000")));
        assertEquals(EstadoSolicitud.EN_REVISION, buroNulo.getEstado());

        when(buroPort.consultarPuntaje(any(), any())).thenReturn(new ResultadoBuro(true, null));
        SolicitudCredito puntajeNulo =
                service.radicar(
                        new RadicarSolicitudCommand(
                                TipoDocumento.CC,
                                "4003",
                                new BigDecimal("500000"),
                                6,
                                new BigDecimal("2000000"),
                                new BigDecimal("500000")));
        assertEquals(EstadoSolicitud.EN_REVISION, puntajeNulo.getEstado());
    }
}
