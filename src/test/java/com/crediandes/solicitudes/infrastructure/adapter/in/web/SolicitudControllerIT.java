package com.crediandes.solicitudes.infrastructure.adapter.in.web;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Prueba de integracion completa (REST -> Aplicacion -> Dominio -> Persistencia JPA + WireMock).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SolicitudControllerIT {

    private static final WireMockServer WIRE_MOCK =
            new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @BeforeAll
    static void startWireMock() {
        WIRE_MOCK.start();
    }

    @AfterAll
    static void stopWireMock() {
        WIRE_MOCK.stop();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("crediandes.buro.base-url", WIRE_MOCK::baseUrl);
        registry.add("crediandes.buro.timeout-ms", () -> "500");
        registry.add("crediandes.listas.base-url", WIRE_MOCK::baseUrl);
    }

    @BeforeEach
    void resetStubs() {
        WIRE_MOCK.resetAll();
        WIRE_MOCK.stubFor(
                WireMock.get(urlPathEqualTo("/api/listas/verificar"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"reportado\": false}")));
    }

    @Test
    void radicaCasoAYConsultaPorIdRetornando201Y200() throws Exception {
        WIRE_MOCK.stubFor(
                WireMock.get(urlPathEqualTo("/api/buro/puntaje"))
                        .withQueryParam("numeroDocumento", equalTo("1001001"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"puntaje\": 720}")));

        String payload =
                """
                {
                  "tipoDocumento": "CC",
                  "numeroDocumento": "1001001",
                  "monto": 3000000,
                  "plazoMeses": 12,
                  "ingresosMensuales": 4500000,
                  "egresosMensuales": 1800000
                }
                """;

        MvcResult postResult =
                mockMvc.perform(
                                post("/api/solicitudes")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(payload))
                        .andExpect(status().isCreated())
                        .andExpect(header().exists("Location"))
                        .andExpect(jsonPath("$.estado").value("APROBADA"))
                        .andExpect(jsonPath("$.cuotaCalculada").value(285424))
                        .andReturn();

        JsonNode json = objectMapper.readTree(postResult.getResponse().getContentAsString());
        String id = json.get("id").asText();

        mockMvc.perform(get("/api/solicitudes/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.estado").value("APROBADA"));
    }

    @Test
    void radicaCasoEYRetornaRechazadaPorListas() throws Exception {
        WIRE_MOCK.stubFor(
                WireMock.get(urlPathEqualTo("/api/listas/verificar"))
                        .withQueryParam("numeroDocumento", equalTo("1001005"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"reportado\": true}")));

        String payload =
                """
                {
                  "tipoDocumento": "CC",
                  "numeroDocumento": "1001005",
                  "monto": 3000000,
                  "plazoMeses": 12,
                  "ingresosMensuales": 4500000,
                  "egresosMensuales": 1800000
                }
                """;

        mockMvc.perform(
                        post("/api/solicitudes")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.cuotaCalculada").isEmpty());
    }

    @Test
    void radicaCasoFConTimeoutSimuladoYRetornaEnRevision() throws Exception {
        WIRE_MOCK.stubFor(
                WireMock.get(urlPathEqualTo("/api/buro/puntaje"))
                        .withQueryParam("numeroDocumento", equalTo("1001006"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withFixedDelay(1000)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"puntaje\": 750}")));

        String payload =
                """
                {
                  "tipoDocumento": "CC",
                  "numeroDocumento": "1001006",
                  "monto": 3000000,
                  "plazoMeses": 12,
                  "ingresosMensuales": 4500000,
                  "egresosMensuales": 1800000
                }
                """;

        mockMvc.perform(
                        post("/api/solicitudes")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.cuotaCalculada").value(285424));
    }

    @Test
    void retorna400CuandoLaFormaDeLaPeticionEsInvalida() throws Exception {
        String payloadInvalido =
                """
                {
                  "tipoDocumento": "CC",
                  "numeroDocumento": "12",
                  "monto": -100,
                  "plazoMeses": 0,
                  "ingresosMensuales": 1000000,
                  "egresosMensuales": 500000
                }
                """;

        mockMvc.perform(
                        post("/api/solicitudes")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payloadInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void retorna422ParaCasoGMontoFueraDeRango() throws Exception {
        String casoG =
                """
                {
                  "tipoDocumento": "CC",
                  "numeroDocumento": "1001007",
                  "monto": 400000,
                  "plazoMeses": 12,
                  "ingresosMensuales": 4500000,
                  "egresosMensuales": 1800000
                }
                """;

        mockMvc.perform(
                        post("/api/solicitudes")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(casoG))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void retorna404CuandoSolicitudNoExiste() throws Exception {
        mockMvc.perform(get("/api/solicitudes/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
