# Evidencia de Despliegue Real en AWS Sandbox (ECS Fargate + RDS + ECR)

**Region:** `us-east-1` · **Fecha:** 2026-12-10  
**Componentes desplegados temporalmente para validacion:**
- **Cluster ECS Fargate:** `crediandes-sandbox`
  - Servicio `solicitudes-svc` (Task Definition `crediandes-solicitudes:1`, `0.5 vCPU`, `1 GB RAM`, puerto `8080`, IP publica temporal `18.212.152.142`)
  - Servicio `buro-mock-svc` (Task Definition `crediandes-buro-mock:1`, `0.25 vCPU`, `0.5 GB RAM`, puerto `8080`, IP publica temporal `44.207.6.173`)
- **Base de datos:** Amazon RDS PostgreSQL (`crediandes-sandbox-db`, `db.t4g.micro`, base `crediandes_solicitudes`) con migracion automatica Flyway `V1__crear_tabla_solicitudes.sql`.
- **Registros de contenedores:** Amazon ECR (`crediandes-solicitudes:1.0`, `crediandes-buro-mock:1.0`).
- **Observabilidad:** Amazon CloudWatch Logs (`/ecs/crediandes-solicitudes`, `/ecs/crediandes-buro-mock`).

## Resultados de Pruebas en Vivo contra AWS ECS Fargate (`http://18.212.152.142:8080`)

1. **Healthcheck (`GET /actuator/health`):**
```json
{"status":"UP"}
```

2. **Caso A (`POST /api/solicitudes` -> `201 Created`, `APROBADA`):**
```json
{"id":"a09271bc-48b5-42f8-9de3-7f5be1ec6bf3","estado":"APROBADA","cuotaCalculada":285424,"motivo":"Solicitud aprobada","fechaCreacion":"2026-12-10T19:04:06.343126345Z"}
```
   **Consulta posterior en RDS (`GET /api/solicitudes/a09271bc-48b5-42f8-9de3-7f5be1ec6bf3` -> `200 OK`):**
```json
{"id":"a09271bc-48b5-42f8-9de3-7f5be1ec6bf3","estado":"APROBADA","cuotaCalculada":285424.00,"motivo":"Solicitud aprobada","fechaCreacion":"2026-12-10T19:04:06.343126Z"}
```

3. **Caso E (`POST /api/solicitudes` -> `201 Created`, `RECHAZADA` por listas SARLAFT):**
```json
{"id":"5164fc57-afcc-4980-87e9-b3de28639250","estado":"RECHAZADA","cuotaCalculada":null,"motivo":"Rechazada por coincidencia en listas restrictivas SARLAFT","fechaCreacion":"2026-12-10T19:03:20.113206195Z"}
```

4. **Caso F (`POST /api/solicitudes` -> `201 Created`, `EN_REVISION` por timeout >2 s):**
```json
{"id":"3fa08a04-1f12-401f-b4c1-a34a4c69efb0","estado":"EN_REVISION","cuotaCalculada":285424,"motivo":"En revision: central de riesgo no disponible o sin respuesta oportuna","fechaCreacion":"2026-12-10T19:03:22.704812449Z"}
```

5. **Caso G (`POST /api/solicitudes` -> `422 Unprocessable Entity`):**
```json
{"timestamp":"2026-12-10T19:03:22.889934213Z","status":422,"error":"Violacion de regla de negocio","message":"El monto debe estar entre 500.000 y 20.000.000 COP","details":[]}
```

## Evidencia en Amazon CloudWatch Logs (`/ecs/crediandes-solicitudes`)
- Migracion Flyway aplicada en RDS: `Successfully applied 1 migration to schema "public", now at version v1`.
- Enmascaramiento PII activo en logs:
  - `Radicando solicitud tipo=CC doc=***1005` -> `evaluada con estado=RECHAZADA`
  - `Radicando solicitud tipo=CC doc=***1006` -> `Falla o timeout consultando buro para doc=***1006` -> `evaluada con estado=EN_REVISION`
  - `Radicando solicitud tipo=CC doc=***1007` (rechazada por regla de negocio `422`).
