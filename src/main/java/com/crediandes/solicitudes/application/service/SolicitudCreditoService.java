package com.crediandes.solicitudes.application.service;

import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.port.in.ConsultarSolicitudUseCase;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudCommand;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudUseCase;
import com.crediandes.solicitudes.domain.port.out.ConsultaBuroPort;
import com.crediandes.solicitudes.domain.port.out.ConsultaListasRestrictivasPort;
import com.crediandes.solicitudes.domain.port.out.SolicitudRepositoryPort;
import com.crediandes.solicitudes.domain.service.CalculadoraCuota;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso de aplicacion para radicar, evaluar y consultar solicitudes de microcredito.
 */
public class SolicitudCreditoService implements RadicarSolicitudUseCase, ConsultarSolicitudUseCase {

    private final ConsultaListasRestrictivasPort listasPort;
    private final ConsultaBuroPort buroPort;
    private final SolicitudRepositoryPort repositoryPort;
    private final CalculadoraCuota calculadoraCuota;

    public SolicitudCreditoService(
            ConsultaListasRestrictivasPort listasPort,
            ConsultaBuroPort buroPort,
            SolicitudRepositoryPort repositoryPort,
            CalculadoraCuota calculadoraCuota) {
        this.listasPort = listasPort;
        this.buroPort = buroPort;
        this.repositoryPort = repositoryPort;
        this.calculadoraCuota = calculadoraCuota;
    }

    @Override
    public SolicitudCredito radicar(RadicarSolicitudCommand command) {
        throw new UnsupportedOperationException("Pendiente de implementacion (TDD RED)");
    }

    @Override
    public Optional<SolicitudCredito> consultarPorId(UUID id) {
        throw new UnsupportedOperationException("Pendiente de implementacion (TDD RED)");
    }
}
