package com.crediandes.solicitudes.domain.port.in;

import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de entrada para consultar una solicitud de microcredito por identificador.
 */
public interface ConsultarSolicitudUseCase {

    Optional<SolicitudCredito> consultarPorId(UUID id);
}
