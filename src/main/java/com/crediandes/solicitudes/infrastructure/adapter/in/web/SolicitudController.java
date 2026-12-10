package com.crediandes.solicitudes.infrastructure.adapter.in.web;

import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.port.in.ConsultarSolicitudUseCase;
import com.crediandes.solicitudes.domain.port.in.RadicarSolicitudUseCase;
import com.crediandes.solicitudes.infrastructure.logging.LogMasker;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Adaptador de entrada REST para radicacion y consulta de solicitudes de microcredito.
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private static final Logger log = LoggerFactory.getLogger(SolicitudController.class);

    private final RadicarSolicitudUseCase radicarSolicitudUseCase;
    private final ConsultarSolicitudUseCase consultarSolicitudUseCase;

    public SolicitudController(
            RadicarSolicitudUseCase radicarSolicitudUseCase,
            ConsultarSolicitudUseCase consultarSolicitudUseCase) {
        this.radicarSolicitudUseCase = radicarSolicitudUseCase;
        this.consultarSolicitudUseCase = consultarSolicitudUseCase;
    }

    @PostMapping
    public ResponseEntity<SolicitudResponse> radicar(@Valid @RequestBody SolicitudRequest request) {
        log.info(
                "Radicando solicitud tipo={} doc={}",
                request.tipoDocumento(),
                LogMasker.enmascararDocumento(request.numeroDocumento()));
        SolicitudCredito resultado = radicarSolicitudUseCase.radicar(request.toCommand());
        log.info("Solicitud {} evaluada con estado={}", resultado.getId(), resultado.getEstado());
        return ResponseEntity.created(URI.create("/api/solicitudes/" + resultado.getId()))
                .body(SolicitudResponse.fromDomain(resultado));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudResponse> consultar(@PathVariable UUID id) {
        return consultarSolicitudUseCase
                .consultarPorId(id)
                .map(SolicitudResponse::fromDomain)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
