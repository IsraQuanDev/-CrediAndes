package com.crediandes.solicitudes.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.crediandes.solicitudes.domain.service.CalculadoraCuota;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraCuotaTest {

    private final CalculadoraCuota calculadora = new CalculadoraCuota();

    @Test
    void calculaCuotaMensualParaCasoA_3MillonesA12Meses() {
        BigDecimal cuota = calculadora.calcularCuotaMensual(new BigDecimal("3000000"), 12);
        assertEquals(new BigDecimal("285424"), cuota);
    }

    @Test
    void calculaCuotaMensualParaCasoB_15MillonesA12Meses() {
        BigDecimal cuota = calculadora.calcularCuotaMensual(new BigDecimal("15000000"), 12);
        assertEquals(new BigDecimal("1427119"), cuota);
    }

    @Test
    void calculaCuotaMensualParaCasoC_15MillonesA36Meses() {
        BigDecimal cuota = calculadora.calcularCuotaMensual(new BigDecimal("15000000"), 36);
        assertEquals(new BigDecimal("597985"), cuota);
    }

    @Test
    void calculaCuotaMensualParaCasoD_500MilA6Meses() {
        BigDecimal cuota = calculadora.calcularCuotaMensual(new BigDecimal("500000"), 6);
        assertEquals(new BigDecimal("89564"), cuota);
    }

    @Test
    void calculaTopeCapacidadPagoComo30PorCientoDelExcedente() {
        BigDecimal tope =
                calculadora.calcularTopeCapacidad(
                        new BigDecimal("3000000"), new BigDecimal("1200000"));
        assertEquals(0, new BigDecimal("540000").compareTo(tope));
    }

    @Test
    void retornaCeroCuandoExcedenteEsCeroONegativoYLanzaErrorSiPlazoInvalido() {
        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(
                        calculadora.calcularTopeCapacidad(
                                new BigDecimal("1000000"), new BigDecimal("1000000"))));
        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(
                        calculadora.calcularTopeCapacidad(
                                new BigDecimal("900000"), new BigDecimal("1000000"))));
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.calcularCuotaMensual(new BigDecimal("1000000"), 0));
    }
}
