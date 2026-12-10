package com.crediandes.solicitudes.infrastructure.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSolicitudRepository extends JpaRepository<SolicitudJpaEntity, UUID> {}
