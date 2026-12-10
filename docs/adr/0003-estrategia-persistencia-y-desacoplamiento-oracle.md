# ADR-0003: Estrategia de Persistencia Dedicada y Desacoplamiento de Oracle Compartida

- **Estado:** Aceptado
- **Fecha:** 2026-10-30
- **Decisores:** Equipo de Arquitectura CrediAndes

## Contexto
Actualmente 6 aplicaciones comparten una misma base de datos Oracle con logica de negocio en procedimientos almacenados. Esto impide desplegar cambios de esquema de forma independiente, acopla fallos entre dominios y eleva los costos de licenciamiento.

## Decision
Asignar al nuevo servicio `solicitudes-credito` una **base de datos PostgreSQL dedicada** (Database-per-Service), versionada con **Flyway** (`V1__crear_tabla_solicitudes.sql`) y accedida unicamente a traves de `SolicitudPersistenceAdapter` (JPA + `ddl-auto: validate`).

## Alternativas consideradas
1. **Seguir escribiendo en la base Oracle compartida:** facilita la convivencia inicial con desembolso y cartera, pero perpetua el acoplamiento de esquema y bloquea la migracion a la nube por licencias y contencion.
2. **Base NoSQL (DynamoDB):** excelente escalabilidad, pero PostgreSQL ofrece ACID nativo para auditoria financiera, migracion sencilla desde DDL relacional y compatibilidad directa con AWS RDS Multi-AZ.

## Consecuencias y Trade-offs
- **Positivas:** autonomia de despliegue, migraciones versionadas y reproducibles, eliminacion de licencias Oracle para este dominio, facil replicacion horizontal sin estado de las instancias Java.
- **Negativas / Costo asumido:** durante la convivencia con el monolito (fases iniciales de Strangler Fig), los modulos de desembolso y cartera no pueden hacer `JOIN` directo a `solicitudes_credito`; deberan consumir `GET /api/solicitudes/{id}` o eventos de dominio.
