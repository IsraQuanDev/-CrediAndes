package com.crediandes.solicitudes.domain.port.out;

import com.crediandes.solicitudes.domain.model.TipoDocumento;

/**
 * Puerto de salida de negocio para verificar listas restrictivas SARLAFT.
 */
public interface ConsultaListasRestrictivasPort {

    boolean estaReportado(TipoDocumento tipoDocumento, String numeroDocumento);
}
