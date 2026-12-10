# ADR-0002: Manejo de Timeout de 2s y Resiliencia en la Consulta al Buro

- **Estado:** Aceptado
- **Fecha:** 2026-10-30
- **Decisores:** Equipo de Arquitectura CrediAndes

## Contexto
Durante la feria anual de credito el trafico se multiplica por 6 y la central de riesgo externa supera frecuentemente los 2 segundos de respuesta. En el monolito actual, estas llamadas bloquean los hilos del servidor de aplicaciones hasta agotar el pool y tumbar todo el sistema.

## Decision
1. Configurar un **timeout estricto de 2.000 ms** por peticion HTTP (`HttpRequest.timeout`) y **1.000 ms** de conexion en `ConsultaBuroHttpAdapter`.
2. Proteger el adaptador con un **Circuit Breaker de Resilience4j** (`failureRateThreshold: 50%`, `slidingWindowSize: 10`, `minimumNumberOfCalls: 5`, `waitDurationInOpenState: 10s`).
3. Ante timeout, error HTTP/red o circuito abierto, retornar `ResultadoBuro.noDisponible()`, llevando la solicitud al estado **`EN_REVISION`** (Regla 6: *nunca se aprueba sin puntaje*).

## Alternativas consideradas
1. **Reintentos automaticos sincronos (Retry x3):** ante una caida del buro multiplicaria la latencia por 3 (>6 s por peticion), empeorando la saturacion durante la feria de credito.
2. **Cola asincrona obligatoria para toda radicacion:** obligaria a cambiar el contrato sincrono `POST /api/solicitudes -> 201` esperado por los canales actuales. Se reserva para una fase posterior de reevaluacion asincrona de solicitudes `EN_REVISION`.

## Consecuencias y Trade-offs
- **Positivas:** la latencia maxima acotada (<2,1 s incluso con buro degradado), cero agotamiento de hilos en picos 6x, falla segura sin aprobaciones riesgosas.
- **Negativas / Costo asumido:** mientras el circuito permanece abierto (10 s), solicitudes que podrian haberse aprobado automaticamente pasan a revision manual operativa (`EN_REVISION`), aumentando temporalmente la cola del equipo de riesgo.
