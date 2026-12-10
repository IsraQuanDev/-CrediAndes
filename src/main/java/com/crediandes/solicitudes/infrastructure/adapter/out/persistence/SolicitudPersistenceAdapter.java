package com.crediandes.solicitudes.infrastructure.adapter.out.persistence;

import com.crediandes.solicitudes.domain.model.SolicitudCredito;
import com.crediandes.solicitudes.domain.port.out.SolicitudRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de salida de persistencia respaldado por Spring Data JPA.
 */
@Repository
public class SolicitudPersistenceAdapter implements SolicitudRepositoryPort {

    private final SpringDataSolicitudRepository repository;

    public SolicitudPersistenceAdapter(SpringDataSolicitudRepository repository) {
        this.repository = repository;
    }

    @Override
    public SolicitudCredito guardar(SolicitudCredito solicitud) {
        SolicitudJpaEntity saved = repository.save(SolicitudJpaEntity.fromDomain(solicitud));
        return saved.toDomain();
    }

    @Override
    public Optional<SolicitudCredito> buscarPorId(UUID id) {
        return repository.findById(id).map(SolicitudJpaEntity::toDomain);
    }
}
