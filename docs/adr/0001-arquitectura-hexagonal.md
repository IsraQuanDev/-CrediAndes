# ADR-0001: Adopcion de Arquitectura Hexagonal (Puertos y Adaptadores)

- **Estado:** Aceptado
- **Fecha:** 2026-10-30
- **Decisores:** Equipo de Arquitectura CrediAndes

## Contexto
El monolito Java EE de 2014 mezcla reglas de negocio (capacidad de pago, tasas, criterios de aprobacion) entre codigo acoplado a contenedores JEE, procedimientos almacenados Oracle y una hoja de calculo manual de Riesgo. Esto provoca ciclos de cambio de 6 semanas y alta fragilidad ante pruebas.

## Decision
Implementar el nuevo servicio `solicitudes-credito` bajo **Arquitectura Hexagonal** con paquetes estrictamente separados:
- `domain` y `application`: Java puro, sin dependencias de Spring, JPA, Jackson ni Resilience4j.
- `domain.port.in` y `domain.port.out`: interfaces expresadas en lenguaje ubicuo de negocio (`ConsultaBuroPort`, `ConsultaListasRestrictivasPort`, `SolicitudRepositoryPort`).
- `infrastructure`: adaptadores intercambiables (REST, JPA/PostgreSQL, HTTP Buro, Listas SARLAFT).
- Cumplimiento verificado automaticamente en cada build mediante **ArchUnit** (`ReglasArquitecturaTest`).

## Alternativas consideradas
1. **Arquitectura en capas tradicional (Controller -> Service `@Service` -> Repository JPA):** mas rapida al inicio, pero acopla las reglas de negocio al ciclo de vida de Spring/Hibernate y dificulta pruebas unitarias y de mutacion sin contexto pesado.
2. **Microservicio con motor de reglas externo (Drools/DMN) desde el dia 1:** agrega complejidad operativa prematura para 6 reglas estables; la arquitectura hexagonal permite introducir un adaptador de reglas mas adelante sin tocar el dominio.

## Consecuencias y Trade-offs
- **Positivas:** pruebas unitarias y PITest en segundos (100% cobertura en dominio/aplicacion), aislamiento total frente a cambios de BD o proveedores externos, fitness functions automaticas en CI.
- **Negativas / Costo asumido:** mayor numero de clases y mapeo explicito entre comandos/entidades de dominio y DTOs/entidades JPA en los adaptadores.
