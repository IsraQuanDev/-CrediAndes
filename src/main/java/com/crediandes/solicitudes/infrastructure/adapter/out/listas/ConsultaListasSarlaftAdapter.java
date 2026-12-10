package com.crediandes.solicitudes.infrastructure.adapter.out.listas;

import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.crediandes.solicitudes.domain.port.out.ConsultaListasRestrictivasPort;
import com.crediandes.solicitudes.infrastructure.logging.LogMasker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Adaptador de salida para consulta de listas restrictivas SARLAFT.
 * Consulta el servicio HTTP externo cuando {@code crediandes.listas.base-url} esta configurado,
 * o usa la lista de referencia configurada para entornos locales/demo.
 */
@Component
public class ConsultaListasSarlaftAdapter implements ConsultaListasRestrictivasPort {

    private static final Logger log = LoggerFactory.getLogger(ConsultaListasSarlaftAdapter.class);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final long timeoutMs;
    private final Set<String> documentosReportados;

    public ConsultaListasSarlaftAdapter(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            @Value("${crediandes.listas.base-url:}") String baseUrl,
            @Value("${crediandes.listas.timeout-ms:1000}") long timeoutMs,
            @Value("${crediandes.listas.documentos-reportados:}") String documentosReportadosCsv) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.baseUrl =
                baseUrl == null
                        ? ""
                        : (baseUrl.endsWith("/")
                                ? baseUrl.substring(0, baseUrl.length() - 1)
                                : baseUrl.trim());
        this.timeoutMs = timeoutMs;
        this.documentosReportados =
                Arrays.stream((documentosReportadosCsv == null ? "" : documentosReportadosCsv).split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean estaReportado(TipoDocumento tipoDocumento, String numeroDocumento) {
        String docEnmascarado = LogMasker.enmascararDocumento(numeroDocumento);
        if (baseUrl.isBlank()) {
            boolean reportado = documentosReportados.contains(numeroDocumento.trim());
            log.debug("Verificacion SARLAFT local doc={} reportado={}", docEnmascarado, reportado);
            return reportado;
        }
        return consultarServicioHttp(tipoDocumento, numeroDocumento, docEnmascarado);
    }

    private boolean consultarServicioHttp(
            TipoDocumento tipoDocumento, String numeroDocumento, String docEnmascarado) {
        String encodedDoc = URLEncoder.encode(numeroDocumento, StandardCharsets.UTF_8);
        URI uri =
                URI.create(
                        baseUrl
                                + "/api/listas/verificar?tipoDocumento="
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
                        "Error HTTP en servicio de listas restrictivas: " + response.statusCode());
            }
            JsonNode root = objectMapper.readTree(response.body());
            boolean reportado = root.path("reportado").asBoolean(false);
            log.debug("Verificacion SARLAFT HTTP doc={} reportado={}", docEnmascarado, reportado);
            return reportado;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consulta SARLAFT interrumpida", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Error consultando listas restrictivas SARLAFT", ex);
        }
    }
}
