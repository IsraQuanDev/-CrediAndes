# Registro de Deuda Tecnica y Plan Strangler Fig

## 1. Registro Priorizado de Deuda Tecnica del Monolito Actual

El diagnostico parte de la situacion real reportada por la gerencia de tecnologia de CrediAndes (monolito Java EE 2014, Oracle compartido por 6 aplicaciones, reglas dispersas en PL/SQL y Excel, despliegues trimestrales de 6 semanas, caidas en feria 6x y credenciales expuestas).

| ID | Deuda tecnica identificada | Principal (Esfuerzo de correccion) | Interes (Costo recurrente si no se atiende) | Prioridad | Accion / Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **DT-01** | **Credenciales de BD en archivos de configuracion y ausencia de modelo de amenazas** | Bajo (1-2 semanas) | **Critico:** brecha de datos de 180.000 asociados, multas regulatorias SFC y riesgo reputacional. | **P0** | **Mitigado en el nuevo servicio** (variables de entorno, Gitleaks, STRIDE, `LogMasker`). Pendiente rotacion en monolito. |
| **DT-02** | **Llamadas sincronas bloqueantes al buro (>2 s) sin timeout ni circuit breaker** | Medio (2-3 semanas) | **Critico:** indisponibilidad total en feria anual (6x trafico), perdida de colocaciones y saturacion de hilos. | **P0** | **Resuelto en el nuevo servicio** (`ConsultaBuroHttpAdapter` con timeout 2 s + Resilience4j + `EN_REVISION`). |
| **DT-03** | **Monolito stateful en 2 servidores fisicos sin elasticidad** | Alto (4-6 semanas) | **Alto:** incapacidad de escalar horizontalmente en picos de demanda, punto unico de falla por hardware. | **P1** | **Resuelto para radicacion** (servicio stateless en contenedores tras balanceador; destino ECS Fargate Auto Scaling). |
| **DT-04** | **Reglas de negocio dispersas entre codigo Java EE, PL/SQL y hoja de calculo manual de Riesgo** | Medio-Alto (4 semanas) | **Alto:** 6 semanas para cambiar tasa o politica; errores humanos y divergencia entre canales. | **P1** | **Centralizado en dominio puro** para radicacion. En Fase 2 se externalizara parametrizacion auditada de tasas. |
| **DT-05** | **Base Oracle compartida por 6 aplicaciones con acoplamiento por tablas y SPs** | Muy Alto (8-12 semanas) | **Alto:** despliegues coordinados riesgosos, licenciamiento Oracle elevado, cuello de botella de I/O. | **P2** | **Desacoplado en radicacion** con PostgreSQL dedicada y Flyway. Desacople gradual del resto en Fases 2-4. |
| **DT-06** | **Despliegues manuales trimestrales sin pipeline automatizado ni pruebas de regresion** | Medio (3 semanas) | **Medio-Alto:** alto MTTR, regresiones frecuentes en produccion y miedo al cambio. | **P1** | **Resuelto para el nuevo servicio** con GitHub Actions, TDD, PITest (91%), JaCoCo (100%) y Trivy. |

---

## 2. Hoja de Ruta Strangler Fig por Fases

```mermaid
flowchart LR
    F0["Fase 0: Cimientos y Seguridad<br/>(Semanas 1-2)"] --> F1["Fase 1: Estrangular Radicacion<br/>(Semanas 3-6)"]
    F1 --> F2["Fase 2: Politicas Dinamicas y Desembolso<br/>(Meses 2-4)"]
    F2 --> F3["Fase 3: Cartera y Eventos<br/>(Meses 5-7)"]
    F3 --> F4["Fase 4: Cobranza y Apagado Monolito<br/>(Meses 8-10)"]
```

| Fase | Alcance funcional | Estrategia tecnica | Criterios de salida (Exit Criteria) |
| :--- | :--- | :--- | :--- |
| **Fase 0: Cimientos DevSecOps y Seguridad** | Remediacion inmediata de secretos y observabilidad en frontera. | Rotar credenciales Oracle expuestas, instalar Proxy/API Gateway frente al monolito y habilitar pipeline CI/CD. | 0 secretos en repositorios (Gitleaks en verde); proxy enrutando 100% del trafico sin regresion; modelo STRIDE aprobado por Seguridad. |
| **Fase 1: Radicacion de Solicitudes (Entregable Actual)** | `POST /api/solicitudes` y `GET /api/solicitudes/{id}` con las 6 reglas de negocio. | Despliegue de `solicitudes-credito` en ECS Fargate (Multi-AZ) + RDS PostgreSQL. Proxy desvia rutas `/api/solicitudes/*` mediante canary (10% -> 50% -> 100%). | 7 casos de aceptacion en verde; cobertura >=80% y mutacion >=70%; carga k6 con p95 < 1 s a 6x trafico simulado; 0 incidentes en canary durante 14 dias. |
| **Fase 2: Desembolso y Parametrizacion de Politicas** | Retirar la hoja de calculo de Riesgo y extraer el modulo de Desembolso. | Nuevo microservicio de Politicas (tasa 2.1% MV y topes versionados con auditoria) + servicio de Desembolso consumiendo eventos `SolicitudAprobada` via SQS/EventBridge. | Cambios de tasa en < 1 dia (vs 6 semanas actuales); hoja de calculo retirada; conciliacion 100% entre radicacion y desembolso por 30 dias. |
| **Fase 3: Cartera y CDC desde Oracle** | Extraer gestion de cuotas, abonos y saldos de cartera. | Patron Outbox + AWS DMS (CDC) para replicar tablas maestras sin detener el monolito; desacople gradual de las otras 5 aplicaciones de la BD compartida. | Latencia de replicacion CDC < 5 s; 0 lecturas directas de cartera nueva sobre Oracle; pruebas de carga de cierre mensual aprobadas. |
| **Fase 4: Cobranza y Retiro del Monolito** | Extraer modulo de Cobranza y decomisar servidores fisicos y Oracle heredado. | Servicio de Cobranza orientado a eventos + archivo historico en S3 (Glacier/Parquet) para cumplimiento regulatorio. | 0% trafico hacia monolito Java EE durante 30 dias; archivo historico auditado; apagado formal de servidores fisicos y cierre de licencias Oracle. |
