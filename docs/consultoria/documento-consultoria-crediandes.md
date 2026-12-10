# Documento de Consultoria y Propuesta de Modernizacion — CrediAndes

**Cliente:** Cooperativa Financiera CrediAndes (180.000 asociados)  
**Alcance:** Servicio de Solicitudes de Microcredito (Fase 1 Strangler Fig) y Hoja de Ruta a AWS  
**Fecha:** Diciembre 2026 · **Version:** 1.0  

---

## 1. Resumen Ejecutivo para la Junta (Sin Tecnicismos)

### El problema que hoy frena a CrediAndes
Cada ano, durante la feria de credito, la demanda de solicitudes se multiplica por seis y el sistema actual deja de responder. Hoy, radicar un microcredito depende de una plataforma construida en 2014 donde conviven seis aplicaciones sobre una sola base de datos y las reglas de aprobacion estan dispersas entre programas antiguos y una hoja de calculo manual. Como resultado, ajustar una tasa o politica toma **seis semanas**, las fallas de la central de riesgo bloquean el sistema completo y una auditoria reciente detecto contrasenas almacenadas sin proteccion y ausencia de analisis de riesgos de seguridad.

### Que entregamos hoy
Entregamos funcionando el primer pilar de la modernizacion: el **nuevo Servicio de Solicitudes de Microcredito**, construido de forma independiente sin detener ni arriesgar la operacion actual de desembolso, cartera y cobranza.
- **Continuidad garantizada en la feria:** si la central de riesgo tarda mas de 2 segundos o falla, el servicio protege la plataforma y envia la solicitud a revision manual sin bloquear a los demas asociados y **sin aprobar creditos sin puntaje**.
- **Reglas unificadas y auditables:** las 6 politicas de monto, plazo, cuota (2,1 % mes vencido), capacidad de pago (tope 30 % del excedente), listas restrictivas y puntaje quedan centralizadas y verificadas automaticamente.
- **Seguridad desde el diseno:** cero credenciales expuestas en el codigo, proteccion de datos personales en registros y validacion automatica en cada cambio antes de llegar a produccion.

### Inversion y retorno esperado en la nube (AWS)
Proponemos una migracion gradual en **cuatro fases a 10 meses** (estrategia *Strangler Fig*) hacia Amazon Web Services:
- **Operacion normal del nuevo servicio:** **~\$281,50 USD/mes** con alta disponibilidad en dos zonas.
- **Mes de feria anual (trafico 6x):** **~\$569,75 USD/mes**, pagando capacidad adicional unicamente durante los dias de pico y evitando comprar servidores fisicos o renovar licencias costosas para todo el ano.
- **Beneficio clave:** reducir el tiempo de cambios de politica de **6 semanas a menos de 1 dia** una vez completada la Fase 2, con cero caidas en feria.

---

## 2. Diagnostico del Monolito Actual y Registro de Deuda Tecnica

### Diagnostico de situacion
1. **Acoplamiento fisico y de datos:** monolito Java EE (2014) en 2 servidores propios compartiendo una unica base Oracle con 6 aplicaciones y logica en procedimientos almacenados.
2. **Gobernanza de reglas fragmentada:** tasas y criterios repartidos entre codigo, PL/SQL y una hoja de calculo manual de Riesgo (6 semanas *time-to-market*, despliegues trimestrales manuales).
3. **Fragilidad ante picos:** trafico 6x en feria + llamadas sincronas bloqueantes al buro (>2 s) agotan hilos y provocan caidas totales.
4. **Exposicion de seguridad:** credenciales de BD en archivos de configuracion y ausencia de modelo de amenazas.

### Registro priorizado de deuda tecnica

| ID | Deuda tecnica | Principal (Esfuerzo) | Interes (Impacto recurrente) | Prioridad | Estado tras Fase 1 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **DT-01** | Secretos en configuracion y falta de modelo de amenazas | Bajo | Critico (brecha de PII de 180k asociados y sanciones) | **P0** | Resuelto en nuevo servicio; rotacion pendiente en monolito |
| **DT-02** | Llamadas al buro sin timeout ni circuit breaker | Medio | Critico (caida total en feria anual 6x) | **P0** | Resuelto (`2 s` timeout + Resilience4j + `EN_REVISION`) |
| **DT-03** | Monolito stateful en 2 servidores fisicos | Alto | Alto (sin elasticidad ni tolerancia a fallos) | **P1** | Resuelto para radicacion (contenedores stateless) |
| **DT-04** | Reglas en PL/SQL y hoja de calculo manual | Medio-Alto | Alto (6 semanas por cambio y riesgo operativo) | **P1** | Centralizado en dominio; parametrizacion en Fase 2 |
| **DT-05** | Base Oracle compartida por 6 aplicaciones | Muy Alto | Alto (licencias y despliegues acoplados) | **P2** | PostgreSQL dedicada en radicacion; resto en Fases 2-4 |
| **DT-06** | Despliegues trimestrales manuales sin CI/CD | Medio | Medio-Alto (alto MTTR y regresiones) | **P1** | Resuelto con pipeline DevSecOps automatizado |

Detalle completo en [registro-deuda-tecnica-y-strangler-fig.md](../arquitectura/registro-deuda-tecnica-y-strangler-fig.md).

---

## 3. Arquitectura del Servicio (C4 Niveles 1 a 3) y Decisiones (ADR)

El servicio `solicitudes-credito` implementa **Arquitectura Hexagonal (Puertos y Adaptadores)** con Java 17 y Spring Boot 3.3.5:
- **Nivel 1 (Contexto):** atiende canales de radicacion (`POST /api/solicitudes`, `GET /api/solicitudes/{id}`), consulta listas SARLAFT antes que la central de riesgo, y convive con el monolito legado (desembolso, cartera, cobranza).
- **Nivel 2 (Contenedores):** balanceador NGINX sin estado distribuyendo trafico Round-Robin hacia 2 replicas stateless (`app-1`, `app-2`) conectadas a PostgreSQL 16 compartida (esquema Flyway `V1`) y adaptadores HTTP hacia buro/SARLAFT.
- **Nivel 3 (Componentes):** nucleo puro (`domain` + `application`) sin dependencias de Spring, JPA, Jackson ni Resilience4j, comunicado mediante puertos en lenguaje de negocio (`ConsultaListasRestrictivasPort`, `ConsultaBuroPort`, `SolicitudRepositoryPort`).

Diagramas C4 completos en [c4-diagramas.md](../arquitectura/c4-diagramas.md).

### Resumen de Decisiones Arquitectonicas (ADR)
- **ADR-0001 — Arquitectura Hexagonal:** aisla las 6 reglas de negocio de frameworks y BD; validado en cada compilacion por ArchUnit. *Trade-off:* mayor numero de clases de mapeo a cambio de pruebas en milisegundos y 91 % de mutacion.
- **ADR-0002 — Timeout 2 s y Circuit Breaker en Buro:** protege hilos con timeout HTTP estricto de 2.000 ms + Resilience4j Circuit Breaker y fallback seguro a `EN_REVISION`. *Trade-off:* cuando el buro degrada, aumenta temporalmente la revision manual, evitando caidas y aprobaciones sin puntaje.
- **ADR-0003 — PostgreSQL Dedicada + Flyway:** elimina el acoplamiento a la Oracle compartida y versiona el esquema. *Trade-off:* el monolito consulta el resultado via API REST/eventos en lugar de `JOIN` SQL.
- **ADR-0004 — Migracion Strangler Fig:** desvia solo `/api/solicitudes` sin reescritura *Big Bang*.

---

## 4. Modelo de Amenazas y Controles (STRIDE)

Se definio un DFD con 4 fronteras de confianza (Perimetro, Contenedores Stateless, Datos Internos y Proveedores Externos) evaluando **10 amenazas STRIDE** trazadas directamente a controles verificados ([modelo-amenazas-stride.md](../seguridad/modelo-amenazas-stride.md)):
- **Suplantacion (T1):** identificadores `UUID v4` no enumerables; mTLS/OIDC proyectado en API Gateway AWS.
- **Manipulacion (T2, T3):** validacion en 2 capas (`400` en DTO `SolicitudRequest` por formato; `422` en dominio por reglas de negocio), JPA parametrizado y reglas ArchUnit + rama `main` protegida.
- **Repudio (T4):** persistencia auditable con `estado`, `cuotaCalculada`, `motivo` y marca temporal UTC `Instant`.
- **Divulgacion de informacion (T5, T6):** enmascaramiento de documentos en logs via `LogMasker` (`***1001`), omision de PII e ingresos en `SolicitudResponse` y errores `500`, cero secretos en `application.yml` (`${DB_PASSWORD:}`), escaneo **Gitleaks** y ejecucion como usuario sin privilegios (`appuser`).
- **Denegacion de servicio (T7, T8):** timeout 2 s + Circuit Breaker Resilience4j + replicas stateless tras balanceador + AWS WAF Rate Limiting en produccion.
- **Elevacion / Supply Chain (T9, T10):** chequeo SARLAFT obligatorio previo al buro (Regla 4), imposibilidad de aprobar sin puntaje (Regla 6) y escaneo **Trivy** (SCA + imagen Docker) bloqueando CVEs `CRITICAL`/`HIGH`.

---

## 5. Estrategia de Calidad: Pruebas, Cobertura, Mutacion y Pipeline

El nucleo de negocio se construyo siguiendo **TDD estricto (Rojo -> Verde -> Refactor)** visible en el historial Git:
1. **Arquitectura verificada (`ReglasArquitecturaTest` — ArchUnit):** 9 verificaciones activas (dominio/aplicacion libres de Spring, JPA, Jackson y Resilience4j; firmas intactas de `ConsultaBuroPort` y `ConsultaListasRestrictivasPort`; aislamiento entre adaptadores `in`/`out`; sin inyeccion por campo ni `System.out`).
2. **Pruebas unitarias y de frontera (Surefire):** **30 pruebas en verde** (0 fallos), cubriendo los 7 casos de aceptacion oficiales (A-G), formula de cuota fija al 2,1 % MV redondeada al peso y fronteras (`500.000`/`20.000.000`, `6`/`36` meses, puntajes `499`/`500`/`650`/`651`, tope 30 %).
3. **Pruebas de integracion por adaptador (Failsafe):** **12 pruebas en verde** (0 fallos):
   - `SolicitudControllerIT` (6 pruebas E2E REST + H2/Flyway + WireMock: casos A, E, F, `400`, `422` caso G, `404`).
   - `ConsultaBuroHttpAdapterIT` (3 pruebas: puntaje exitoso, timeout simulado -> `EN_REVISION`, apertura de Circuit Breaker Resilience4j tras fallos consecutivos).
   - `ConsultaListasSarlaftAdapterIT` (2 pruebas: HTTP WireMock y lista local) y `SolicitudPersistenceAdapterIT` (1 prueba JPA + Flyway).
4. **Cobertura y Mutacion (observados en `mvn verify` y `pitest`):**
   - **JaCoCo (dominio y aplicacion):** **100 % cobertura de lineas** (98/98; umbral bloqueante >= 80 %).
   - **PITest (dominio y aplicacion):** **91 % puntaje de mutacion** (48/53 mutantes eliminados; umbral bloqueante >= 70 %, 0 mutantes sin cobertura).
5. **Pipeline DevSecOps (`.github/workflows/ci-devsecops.yml`):** automatiza `mvn verify`, `pitest`, Gitleaks, Trivy FS (SCA), `docker build` y Trivy imagen, con controles documentados de proteccion sobre `main`.

---

## 6. Escalabilidad: Diseno Stateless y Pruebas k6

Para resolver las caidas de la feria anual (trafico 6x), el servicio fue disenado 100 % sin estado en memoria (`docker-compose.yml` + `nginx/nginx.conf`):
- 2 replicas (`app-1`, `app-2`) detras de NGINX (Round-Robin sin *sticky sessions*) compartiendo PostgreSQL 16 y un simulador WireMock (`buro-mock`) configurado con los casos A-F.
- Script **`k6/load-test.js`** con escenario de 25 a **50 usuarios virtuales concurrentes** ejecutando `POST /api/solicitudes` + `GET /api/solicitudes/{id}` y umbrales bloqueantes `p(95) < 1000 ms` y tasa de error `< 1 %`.
- **Resultados medidos en ejecucion real sobre Docker Compose (2 replicas + NGINX + PostgreSQL):**
  - `5.102` peticiones (`102,10 req/s`) en `2.551` iteraciones con **0,00 % de errores** (`10.204/10.204` checks en verde).
  - **Latencia `p(95)` = `468,63 ms`** (promedio `198,19 ms`, mediana `97,81 ms`), cumpliendo con amplio margen el requisito `< 1.000 ms` ([guia-y-metricas-k6.md](../escalabilidad/guia-y-metricas-k6.md)).

---

## 7. Arquitectura Objetivo en AWS, Estrategia 7 R, Costos y Hoja de Ruta

- **Topologia AWS Multi-AZ:** Route 53 + AWS WAF -> ALB (TLS 1.3) -> **Amazon ECS Fargate** (subred privada, autoescalamiento 2 a 8 tareas) -> **Amazon RDS PostgreSQL Multi-AZ** (cifrado KMS) + Secrets Manager + CloudWatch + ECR + EventBridge/SQS ([arquitectura-aws-y-costos.md](../nube/arquitectura-aws-y-costos.md)).
- **Estrategia 7 R:**
  - *Refactor:* Originacion/Radicacion, Adaptadores Buro/SARLAFT, desacople progresivo de Oracle.
  - *Replace:* Hoja de calculo de Riesgo por servicio de politicas versionado.
  - *Replatform -> Refactor:* Desembolso y Cartera hacia contenedores/eventos.
  - *Retain (temporal) -> Refactor:* Cobranza en fase final.
  - *Retire:* Servidores fisicos propios y licencias Oracle al cierre de Fase 4.
- **Costos mensuales estimados (`us-east-1`):** **~\$281,50 USD/mes** en operacion normal vs **~\$569,75 USD/mes** en mes de feria 6x.
- **Enlace AWS Pricing Calculator (R11):** https://calculator.aws/#/estimate?id=16406b5e3383dfe4bedf4fa892fb66f6ba755db5
- **Hoja de ruta Strangler Fig:** Fase 0 (Cimientos/Secretos, sem 1-2) -> Fase 1 (Radicacion actual, sem 3-6) -> Fase 2 (Politicas dinamicas + Desembolso, meses 2-4) -> Fase 3 (Cartera + CDC Oracle, meses 5-7) -> Fase 4 (Cobranza + Apagado monolito, meses 8-10), cada una con criterios de salida medibles.

---

## 8. Riesgos y Proximos Pasos

| Riesgo | Probabilidad / Impacto | Mitigacion |
| :--- | :--- | :--- |
| Latencia o caida prolongada de central de riesgo externa | Alta / Alto | Circuit Breaker Resilience4j + timeout 2 s + cola asincrona de reevaluacion en Fase 2 |
| Divergencia de datos entre PostgreSQL nueva y Oracle legado | Media / Alto | Contratos API versionados (`GET /api/solicitudes/{id}`), patron Outbox y AWS DMS CDC en Fase 3 |
| Demora en adopcion operativa de solicitudes `EN_REVISION` | Media / Medio | Bandeja priorizada para analistas de Riesgo con SLA definido antes del paso a produccion 100 % |
| Resistencia organizacional a practicas DevSecOps / CI | Baja / Medio | Habilitar proteccion de `main`, capacitacion TDD/ArchUnit y acompanamiento en Fase 0-1 |

**Proximos pasos inmediatos (proximos 15 dias):**
1. Activar proteccion de rama `main` en GitHub y confirmar ejecucion en verde del workflow `ci-devsecops.yml`.
2. Rotar credenciales de Oracle en el monolito actual (DT-01 P0) e iniciar piloto controlado de Fase 1 en cuenta sandbox AWS (ECS Fargate + RDS) con destruccion posterior de recursos.
3. Realizar prueba piloto con analistas de Riesgo sobre la bandeja de solicitudes `EN_REVISION` antes de habilitar enrutamiento productivo.
