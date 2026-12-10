package com.crediandes.solicitudes.domain.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Servicio de dominio para el calculo de la cuota fija mensual de microcreditos
 * y la capacidad maxima de endeudamiento mensual.
 */
public class CalculadoraCuota {

    private static final BigDecimal TASA_MENSUAL = new BigDecimal("0.021");
    private static final BigDecimal PORCENTAJE_CAPACIDAD = new BigDecimal("0.30");
    private static final int ESCALA_INTERMEDIA = 16;

    public BigDecimal calcularCuotaMensual(BigDecimal monto, int plazoMeses) {
        Objects.requireNonNull(monto, "monto es obligatorio");
        if (plazoMeses <= 0) {
            throw new IllegalArgumentException("El plazo en meses debe ser positivo");
        }
        BigDecimal unoMasI = BigDecimal.ONE.add(TASA_MENSUAL);
        BigDecimal potenciaNegativa =
                BigDecimal.ONE.divide(unoMasI.pow(plazoMeses), ESCALA_INTERMEDIA, RoundingMode.HALF_UP);
        BigDecimal denominador = BigDecimal.ONE.subtract(potenciaNegativa);
        BigDecimal numerador = monto.multiply(TASA_MENSUAL);
        return numerador.divide(denominador, 0, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularTopeCapacidad(
            BigDecimal ingresosMensuales, BigDecimal egresosMensuales) {
        Objects.requireNonNull(ingresosMensuales, "ingresosMensuales es obligatorio");
        Objects.requireNonNull(egresosMensuales, "egresosMensuales es obligatorio");
        BigDecimal excedente = ingresosMensuales.subtract(egresosMensuales);
        if (excedente.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return excedente.multiply(PORCENTAJE_CAPACIDAD);
    }
}
