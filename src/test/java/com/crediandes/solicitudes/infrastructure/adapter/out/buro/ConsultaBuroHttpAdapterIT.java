package com.crediandes.solicitudes.infrastructure.adapter.out.buro;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.crediandes.solicitudes.domain.model.ResultadoBuro;
import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.net.http.HttpClient;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Prueba de integracion del adaptador HTTP del buro:
 * verifica consulta exitosa, timeout simulado (>2s) y apertura de Circuit Breaker (Resilience4j).
 */
class ConsultaBuroHttpAdapterIT {

    private WireMockServer wireMock;
    private CircuitBreaker circuitBreaker;
    private ConsultaBuroHttpAdapter adapter;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();

        CircuitBreakerConfig cbConfig =
                CircuitBreakerConfig.custom()
                        .failureRateThreshold(50)
                        .slidingWindowSize(4)
                        .minimumNumberOfCalls(4)
                        .waitDurationInOpenState(Duration.ofSeconds(10))
                        .build();
        circuitBreaker = CircuitBreaker.of("buroTest", cbConfig);

        adapter =
                new ConsultaBuroHttpAdapter(
                        HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build(),
                        new ObjectMapper(),
                        circuitBreaker,
                        wireMock.baseUrl(),
                        800);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    void retornaPuntajeCuandoBuroRespondeDentroDelTimeout() {
        wireMock.stubFor(
                get(urlPathEqualTo("/api/buro/puntaje"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"puntaje\": 720}")));

        ResultadoBuro resultado = adapter.consultarPuntaje(TipoDocumento.CC, "1001001");

        assertTrue(resultado.disponible());
        assertEquals(720, resultado.puntaje());
    }

    @Test
    void retornaNoDisponibleCuandoBuroSuperaTimeoutSimulado() {
        wireMock.stubFor(
                get(urlPathEqualTo("/api/buro/puntaje"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withFixedDelay(1500)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"puntaje\": 720}")));

        ResultadoBuro resultado = adapter.consultarPuntaje(TipoDocumento.CC, "1001006");

        assertFalse(resultado.disponible());
        assertNull(resultado.puntaje());
    }

    @Test
    void abreCircuitBreakerDespuesDeFallasConsecutivasYEvitaLlamadasPosteriores() {
        wireMock.stubFor(
                get(urlPathEqualTo("/api/buro/puntaje"))
                        .willReturn(aResponse().withStatus(503)));

        for (int i = 0; i < 4; i++) {
            ResultadoBuro res = adapter.consultarPuntaje(TipoDocumento.CC, "100999" + i);
            assertFalse(res.disponible());
        }

        assertEquals(CircuitBreaker.State.OPEN, circuitBreaker.getState());

        ResultadoBuro rechazadoPorCircuito =
                adapter.consultarPuntaje(TipoDocumento.CC, "1009999");
        assertFalse(rechazadoPorCircuito.disponible());
        wireMock.verify(4, getRequestedFor(urlPathEqualTo("/api/buro/puntaje")));
    }
}
