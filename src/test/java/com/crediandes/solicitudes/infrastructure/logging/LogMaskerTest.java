package com.crediandes.solicitudes.infrastructure.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LogMaskerTest {

    @Test
    void enmascaraDocumentoDejandoUltimosCuatroDigitos() {
        assertEquals("***1001", LogMasker.enmascararDocumento("1001001"));
        assertEquals("******7890", LogMasker.enmascararDocumento("1234567890"));
    }

    @Test
    void enmascaraTotalmenteDocumentosCortosONulos() {
        assertEquals("****", LogMasker.enmascararDocumento(null));
        assertEquals("****", LogMasker.enmascararDocumento("   "));
        assertEquals("****", LogMasker.enmascararDocumento("1234"));
    }
}
