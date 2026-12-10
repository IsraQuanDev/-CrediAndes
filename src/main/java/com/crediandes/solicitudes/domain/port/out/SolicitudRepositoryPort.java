package com.crediandes.solicitudes.domain.port.out;

import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de salida de negocio para persistir y recuperar solicitudes de microcredito.
 */
public interface SolicitudRepositoryPort {

    SolicitudCredito guardar(SolicitudCredito solicitud);

    Optional<SolicitudCredito> buscarPorId(UUID id);
}
