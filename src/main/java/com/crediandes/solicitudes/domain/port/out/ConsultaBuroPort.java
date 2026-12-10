package com.crediandes.solicitudes.domain.port.out;

import com.crediandes.solicitudes.domain.model.ResultadoBuro;
import com.crediandes.solicitudes.domain.model.TipoDocumento;

/**
 * Puerto de salida de negocio para consultar el puntaje crediticio en la central de riesgo.
 */
public interface ConsultaBuroPort {

    ResultadoBuro consultarPuntaje(TipoDocumento tipoDocumento, String numeroDocumento);
}
