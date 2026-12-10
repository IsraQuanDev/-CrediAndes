CREATE TABLE IF NOT EXISTS solicitudes_credito (
    id UUID PRIMARY KEY,
    tipo_documento VARCHAR(20) NOT NULL,
    numero_documento VARCHAR(30) NOT NULL,
    monto NUMERIC(15, 2) NOT NULL,
    plazo_meses INTEGER NOT NULL,
    ingresos_mensuales NUMERIC(15, 2) NOT NULL,
    egresos_mensuales NUMERIC(15, 2) NOT NULL,
    cuota_calculada NUMERIC(15, 2),
    estado VARCHAR(20) NOT NULL,
    motivo VARCHAR(255) NOT NULL,
    fecha_creacion TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_solicitudes_documento
    ON solicitudes_credito (tipo_documento, numero_documento);
