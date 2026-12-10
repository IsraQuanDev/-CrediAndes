# ADR-0004: Estrategia de Migracion Progresiva mediante Strangler Fig

- **Estado:** Aceptado
- **Fecha:** 2026-10-30
- **Decisores:** Equipo de Arquitectura CrediAndes

## Contexto
Reescribir el monolito Java EE completo (originacion, desembolso, cartera, cobranza) en un enfoque *Big Bang* representa un riesgo operativo inaceptable para 180.000 asociados y retrasaria meses la resolucion del cuello de botella de la feria de credito.

## Decision
Aplicar el patron **Strangler Fig** colocando una capa de enrutamiento (NGINX / API Gateway) frente al monolito:
- **Fase 1 (actual):** enrutar `POST /api/solicitudes` y `GET /api/solicitudes/{id}` al nuevo microservicio `solicitudes-credito`, manteniendo desembolso, cartera y cobranza en el monolito.
- **Fases siguientes:** extraer progresivamente politicas dinamicas, desembolso, cartera y cobranza mediante eventos de dominio y criterios de salida medibles antes de apagar cada modulo legado.

## Alternativas consideradas
1. **Reemplazo Big Bang:** alto riesgo de regresion, largo tiempo sin entregar valor a negocio.
2. **Lift & Shift completo del monolito a EC2 sin descomponer:** resuelve infraestructura fisica pero mantiene los despliegues trimestrales de 6 semanas, las reglas en Oracle/Excel y el bloqueo de hilos por el buro.

## Consecuencias y Trade-offs
- **Positivas:** entrega temprana de valor en el punto de mayor dolor (radicacion en feria 6x), riesgo acotado por modulo, coexistencia segura con rollback inmediato por ruta en el proxy/API Gateway.
- **Negativas / Costo asumido:** periodo transitorio de operacion hibrida (nube/contenedores + centro de datos propio) que requiere monitoreo unificado y sincronizacion contractual entre APIs nuevas y modulos legados.
