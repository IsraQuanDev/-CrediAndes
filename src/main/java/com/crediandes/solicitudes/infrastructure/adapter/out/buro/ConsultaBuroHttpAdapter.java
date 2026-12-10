package com.crediandes.solicitudes.infrastructure.adapter.out.buro;

import com.crediandes.solicitudes.domain.model.ResultadoBuro;
import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.crediandes.solicitudes.domain.port.out.ConsultaBuroPort;
import com.crediandes.solicitudes.infrastructure.logging.LogMasker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Adaptador HTTP para consultar la central de riesgo con timeout estricto de 2s
 * y proteccion mediante Circuit Breaker (Resilience4j).
 */
@Component
public class ConsultaBuroHttpAdapter implements ConsultaBuroPort {

    private static final Logger log = LoggerFactory.getLogger(ConsultaBuroHttpAdapter.class);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final CircuitBreaker circuitBreaker;
    private final String baseUrl;
    private final long timeoutMs;

    public ConsultaBuroHttpAdapter(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            CircuitBreaker buroCircuitBreaker,
            @Value("${crediandes.buro.base-url}") String baseUrl,
            @Value("${crediandes.buro.timeout-ms:2000}") long timeoutMs) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.circuitBreaker = buroCircuitBreaker;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public ResultadoBuro consultarPuntaje(TipoDocumento tipoDocumento, String numeroDocumento) {
        String docEnmascarado = LogMasker.enmascararDocumento(numeroDocumento);
        try {
            return circuitBreaker.executeSupplier(
                    () -> ejecutarConsultaHttp(tipoDocumento, numeroDocumento, docEnmascarado));
        } catch (CallNotPermittedException ex) {
            log.warn(
                    "Circuit breaker abierto para buro al consultar doc={}, se aplica fallback EN_REVISION",
                    docEnmascarado);
            return ResultadoBuro.noDisponible();
        } catch (RuntimeException ex) {
            log.warn(
                    "Falla o timeout consultando buro para doc={} motivo={}",
                    docEnmascarado,
                    ex.getMessage());
            return ResultadoBuro.noDisponible();
        }
    }

    private ResultadoBuro ejecutarConsultaHttp(
            TipoDocumento tipoDocumento, String numeroDocumento, String docEnmascarado) {
        String encodedDoc = URLEncoder.encode(numeroDocumento, StandardCharsets.UTF_8);
        URI uri =
                URI.create(
                        baseUrl
                                + "/api/buro/puntaje?tipoDocumento="
                                + tipoDocumento.name()
                                + "&numeroDocumento="
                                + encodedDoc);
        HttpRequest request =
                HttpRequest.newBuilder(uri)
                        .timeout(Duration.ofMillis(timeoutMs))
                        .GET()
                        .header("Accept", "application/json")
                        .build();
        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Respuesta HTTP no exitosa del buro: " + response.statusCode());
            }
            JsonNode root = objectMapper.readTree(response.body());
            if (!root.hasNonNull("puntaje")) {
                throw new IllegalStateException("Respuesta del buro sin campo puntaje");
            }
            int puntaje = root.get("puntaje").asInt();
            log.debug("Puntaje obtenido del buro para doc={}", docEnmascarado);
            return ResultadoBuro.conPuntaje(puntaje);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consulta al buro interrumpida", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Error de E/S o timeout consultando el buro", ex);
        }
    }
}
