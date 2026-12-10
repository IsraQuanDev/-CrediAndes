package com.crediandes.solicitudes.infrastructure.adapter.out.listas;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.net.http.HttpClient;
import org.junit.jupiter.api.Test;

/**
 * Prueba de integracion del adaptador de listas restrictivas SARLAFT.
 */
class ConsultaListasSarlaftAdapterIT {

    @Test
    void consultaServicioHttpDeListasRestrictivas() {
        WireMockServer wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
        try {
            wireMock.stubFor(
                    get(urlPathEqualTo("/api/listas/verificar"))
                            .willReturn(
                                    aResponse()
                                            .withStatus(200)
                                            .withHeader("Content-Type", "application/json")
                                            .withBody("{\"reportado\": true}")));

            ConsultaListasSarlaftAdapter adapter =
                    new ConsultaListasSarlaftAdapter(
                            HttpClient.newHttpClient(),
                            new ObjectMapper(),
                            wireMock.baseUrl(),
                            1000,
                            "");

            assertTrue(adapter.estaReportado(TipoDocumento.CC, "1001005"));
        } finally {
            wireMock.stop();
        }
    }

    @Test
    void verificaListaLocalCuandoNoHayUrlExternaConfigurada() {
        ConsultaListasSarlaftAdapter adapter =
                new ConsultaListasSarlaftAdapter(
                        HttpClient.newHttpClient(),
                        new ObjectMapper(),
                        "",
                        1000,
                        "999999999,1001005");

        assertTrue(adapter.estaReportado(TipoDocumento.CC, "1001005"));
        assertFalse(adapter.estaReportado(TipoDocumento.CC, "1001001"));
    }
}
