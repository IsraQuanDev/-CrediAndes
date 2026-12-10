package com.crediandes.solicitudes.domain.model;

/**
 * Resultado de la consulta a la central de riesgo (buro de credito).
 * Si {@code disponible} es {@code false}, no existe puntaje valido (timeout o falla).
 */
public record ResultadoBuro(boolean disponible, Integer puntaje) {

    public static ResultadoBuro conPuntaje(int puntaje) {
        return new ResultadoBuro(true, puntaje);
    }

    public static ResultadoBuro noDisponible() {
        return new ResultadoBuro(false, null);
    }
}
