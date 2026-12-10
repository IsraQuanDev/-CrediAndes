package com.crediandes.solicitudes.domain.port.in;

import com.crediandes.solicitudes.domain.model.SolicitudCredito;

/**
 * Puerto de entrada para radicar y evaluar una nueva solicitud de microcredito.
 */
public interface RadicarSolicitudUseCase {

    SolicitudCredito radicar(RadicarSolicitudCommand command);
}
