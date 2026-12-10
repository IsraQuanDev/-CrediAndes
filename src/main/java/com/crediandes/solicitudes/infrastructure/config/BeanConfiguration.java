package com.crediandes.solicitudes.infrastructure.config;

import com.crediandes.solicitudes.application.service.SolicitudCreditoService;
import com.crediandes.solicitudes.domain.port.out.ConsultaBuroPort;
import com.crediandes.solicitudes.domain.port.out.ConsultaListasRestrictivasPort;
import com.crediandes.solicitudes.domain.port.out.SolicitudRepositoryPort;
import com.crediandes.solicitudes.domain.service.CalculadoraCuota;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de beans de Spring para conectar el nucleo hexagonal con los adaptadores.
 */
@Configuration
public class BeanConfiguration {

    @Bean
    public CalculadoraCuota calculadoraCuota() {
        return new CalculadoraCuota();
    }

    @Bean
    public SolicitudCreditoService solicitudCreditoService(
            ConsultaListasRestrictivasPort listasPort,
            ConsultaBuroPort buroPort,
            SolicitudRepositoryPort repositoryPort,
            CalculadoraCuota calculadoraCuota) {
        return new SolicitudCreditoService(listasPort, buroPort, repositoryPort, calculadoraCuota);
    }

    @Bean
    public HttpClient httpClient(
            @Value("${crediandes.buro.connect-timeout-ms:1000}") long connectTimeoutMs) {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
    }

    @Bean
    public CircuitBreaker buroCircuitBreaker(
            @Value("${crediandes.buro.circuit-breaker.failure-rate-threshold:50}")
                    float failureRateThreshold,
            @Value("${crediandes.buro.circuit-breaker.sliding-window-size:10}")
                    int slidingWindowSize,
            @Value("${crediandes.buro.circuit-breaker.wait-duration-open-ms:10000}")
                    long waitDurationOpenMs) {
        CircuitBreakerConfig config =
                CircuitBreakerConfig.custom()
                        .failureRateThreshold(failureRateThreshold)
                        .slidingWindowSize(slidingWindowSize)
                        .minimumNumberOfCalls(5)
                        .waitDurationInOpenState(Duration.ofMillis(waitDurationOpenMs))
                        .permittedNumberOfCallsInHalfOpenState(2)
                        .build();
        return CircuitBreaker.of("buroCredito", config);
    }
}
