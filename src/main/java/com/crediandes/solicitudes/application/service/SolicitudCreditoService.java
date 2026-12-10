package com.crediandes.solicitudes.application.service;

import com.crediandes.solicitudes.domain.exception.ReglaNegocioException;
import com.crediandes.solicitudes.domain.model.EstadoSolicitud;
import com.crediandes.solicitudes.domain.model.ResultadoBuro;
import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.port.in.ConsultarSolicitudUseCase;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudCommand;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudUseCase;
import com.crediandes.solicitudes.domain.port.out.ConsultaBuroPort;
import com.crediandes.solicitudes.domain.port.out.ConsultaListasRestrictivasPort;
import com.crediandes.solicitudes.domain.port.out.SolicitudRepositoryPort;
import com.crediandes.solicitudes.domain.service.CalculadoraCuota;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso de aplicacion para radicar, evaluar y consultar solicitudes de microcredito.
 */
public class SolicitudCreditoService implements RadicarSolicitudUseCase, ConsultarSolicitudUseCase {

    private static final BigDecimal MONTO_MINIMO = new BigDecimal("500000");
    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("20000000");
    private static final int PLAZO_MINIMO = 6;
    private static final int PLAZO_MAXIMO = 36;
    private static final int PUNTAJE_MINIMO_REVISION = 500;
    private static final int PUNTAJE_MAXIMO_REVISION = 650;

    private final ConsultaListasRestrictivasPort listasPort;
    private final ConsultaBuroPort buroPort;
    private final SolicitudRepositoryPort repositoryPort;
    private final CalculadoraCuota calculadoraCuota;

    public SolicitudCreditoService(
            ConsultaListasRestrictivasPort listasPort,
            ConsultaBuroPort buroPort,
            SolicitudRepositoryPort repositoryPort,
            CalculadoraCuota calculadoraCuota) {
        this.listasPort = Objects.requireNonNull(listasPort, "listasPort es obligatorio");
        this.buroPort = Objects.requireNonNull(buroPort, "buroPort es obligatorio");
        this.repositoryPort = Objects.requireNonNull(repositoryPort, "repositoryPort es obligatorio");
        this.calculadoraCuota = Objects.requireNonNull(calculadoraCuota, "calculadoraCuota es obligatorio");
    }

    @Override
    public SolicitudCredito radicar(RadicarSolicitudCommand command) {
        Objects.requireNonNull(command, "command es obligatorio");
        validarReglasBasicas(command);

        if (listasPort.estaReportado(command.tipoDocumento(), command.numeroDocumento())) {
            return guardarResultado(
                    command,
                    null,
                    EstadoSolicitud.RECHAZADA,
                    "Rechazada por coincidencia en listas restrictivas SARLAFT");
        }

        BigDecimal cuota =
                calculadoraCuota.calcularCuotaMensual(command.monto(), command.plazoMeses());

        ResultadoBuro resultadoBuro =
                buroPort.consultarPuntaje(command.tipoDocumento(), command.numeroDocumento());
        if (resultadoBuro == null || !resultadoBuro.disponible() || resultadoBuro.puntaje() == null) {
            return guardarResultado(
                    command,
                    cuota,
                    EstadoSolicitud.EN_REVISION,
                    "En revision: central de riesgo no disponible o sin respuesta oportuna");
        }

        return evaluarPuntajeYCapacidad(command, cuota, resultadoBuro.puntaje());
    }

    @Override
    public Optional<SolicitudCredito> consultarPorId(UUID id) {
        Objects.requireNonNull(id, "id es obligatorio");
        return repositoryPort.buscarPorId(id);
    }

    private void validarReglasBasicas(RadicarSolicitudCommand command) {
        if (command.monto().compareTo(MONTO_MINIMO) < 0
                || command.monto().compareTo(MONTO_MAXIMO) > 0) {
            throw new ReglaNegocioException(
                    "El monto debe estar entre 500.000 y 20.000.000 COP");
        }
        if (command.plazoMeses() < PLAZO_MINIMO || command.plazoMeses() > PLAZO_MAXIMO) {
            throw new ReglaNegocioException("El plazo debe estar entre 6 y 36 meses");
        }
        if (command.ingresosMensuales().compareTo(BigDecimal.ZERO) < 0
                || command.egresosMensuales().compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException(
                    "Los ingresos y egresos mensuales no pueden ser negativos");
        }
    }

    private SolicitudCredito evaluarPuntajeYCapacidad(
            RadicarSolicitudCommand command, BigDecimal cuota, int puntaje) {
        if (puntaje < PUNTAJE_MINIMO_REVISION) {
            return guardarResultado(
                    command,
                    cuota,
                    EstadoSolicitud.RECHAZADA,
                    "Rechazada por puntaje de buro menor a 500");
        }
        if (puntaje <= PUNTAJE_MAXIMO_REVISION) {
            return guardarResultado(
                    command,
                    cuota,
                    EstadoSolicitud.EN_REVISION,
                    "En revision por puntaje de buro entre 500 y 650");
        }

        BigDecimal topeCapacidad =
                calculadoraCuota.calcularTopeCapacidad(
                        command.ingresosMensuales(), command.egresosMensuales());
        if (cuota.compareTo(topeCapacidad) <= 0) {
            return guardarResultado(command, cuota, EstadoSolicitud.APROBADA, "Solicitud aprobada");
        }

        return guardarResultado(
                command,
                cuota,
                EstadoSolicitud.RECHAZADA,
                "Rechazada por capacidad de pago insuficiente (tope "
                        + topeCapacidad.stripTrailingZeros().toPlainString()
                        + " COP)");
    }

    private SolicitudCredito guardarResultado(
            RadicarSolicitudCommand command,
            BigDecimal cuota,
            EstadoSolicitud estado,
            String motivo) {
        SolicitudCredito solicitud =
                new SolicitudCredito(
                        UUID.randomUUID(),
                        command.tipoDocumento(),
                        command.numeroDocumento(),
                        command.monto(),
                        command.plazoMeses(),
                        command.ingresosMensuales(),
                        command.egresosMensuales(),
                        cuota,
                        estado,
                        motivo,
                        Instant.now());
        return repositoryPort.guardar(solicitud);
    }
}
