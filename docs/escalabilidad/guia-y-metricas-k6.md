# Guia de Escalabilidad Stateless y Prueba de Carga con k6

## 1. Arquitectura Sin Estado (Stateless)
El servicio `solicitudes-credito` no almacena sesiones HTTP ni estado en memoria local entre peticiones:
- Toda solicitud radicada se persiste de forma atomica en **PostgreSQL compartida** (`solicitudes_credito`).
- Las replicas `app-1` y `app-2` corren detras de **NGINX** con balanceo Round-Robin sin *sticky sessions*, por lo que una solicitud creada en `app-1` (`POST /api/solicitudes`) puede consultarse inmediatamente en `app-2` (`GET /api/solicitudes/{id}`).
- NGINX expone el encabezado de diagnostico `X-Upstream-Addr` para demostrar en vivo la distribucion entre replicas.

## 2. Topologia Local (Docker Compose)
- `nginx`: puerto `8080` -> distribuye hacia `app-1:8080` y `app-2:8080`.
- `postgres`: PostgreSQL 16 compartido con esquema gestionado por Flyway (`V1__crear_tabla_solicitudes.sql`).
- `buro-mock`: WireMock respondiendo casos A-F (incluyendo retardo de 2.500 ms para el documento `1001006` y 25 ms para pruebas de carga).

## 3. Como Ejecutar el Entorno y la Prueba k6 (50 VUs, p95 < 1s)

```bash
# 1. Levantar las 2 replicas, NGINX, PostgreSQL y WireMock
docker compose up -d --build

# 2. Verificar que NGINX balancea entre ambas replicas
curl -i http://localhost:8080/actuator/health

# 3. Ejecutar prueba de carga k6 (50 usuarios virtuales, umbral p95 < 1000 ms)
docker run --rm --network host -v "${PWD}/k6:/scripts" grafana/k6 run /scripts/load-test.js
```

### Criterios de Aceptacion de Carga (R10)
Definidos directamente como `thresholds` bloqueantes en [`k6/load-test.js`](../../k6/load-test.js):
- `http_req_duration`: `p(95) < 1000` ms (1 segundo).
- `http_req_failed`: `rate < 0.01` (menos del 1% de errores).
- Escenario de carga: rampa a 25 VUs (10 s) -> sostenido a **50 VUs** (30 s) -> rampa descendente (10 s), ejecutando `POST /api/solicitudes` + `GET /api/solicitudes/{id}` en cada iteracion.

> [!IMPORTANT]
> **Nota de verificacion local:** El script `k6/load-test.js`, el `docker-compose.yml` y el balanceador `nginx/nginx.conf` fueron creados y revisados en este repositorio; su ejecucion en vivo requiere tener iniciado el daemon de Docker Desktop y/o el binario `k6` en el entorno de ejecucion.
