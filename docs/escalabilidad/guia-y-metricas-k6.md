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
docker run --rm --network softwarearchitecturecloud_default -e BASE_URL=http://nginx -v "${PWD}/k6:/scripts" grafana/k6 run /scripts/load-test.js
```

### Criterios de Aceptacion de Carga (R10)
Definidos directamente como `thresholds` bloqueantes en [`k6/load-test.js`](../../k6/load-test.js):
- `http_req_duration`: `p(95) < 1000` ms (1 segundo).
- `http_req_failed`: `rate < 0.01` (menos del 1% de errores).
- Escenario de carga: rampa a 25 VUs (10 s) -> sostenido a **50 VUs** (30 s) -> rampa descendente (10 s), ejecutando `POST /api/solicitudes` + `GET /api/solicitudes/{id}` en cada iteracion.

### Resultados Reales Observados (2 Replicas + NGINX + PostgreSQL 16)
Ejecutado el 2026-12-10 contra `docker-compose.yml` (`app-1`, `app-2`, `nginx`, `postgres`, `buro-mock`):
- **Total de peticiones (`http_reqs`):** `5.102` peticiones (`102,10 req/s`) en `2.551` iteraciones (`50` VUs max).
- **Aserciones (`checks`):** `10.204 / 10.204` aprobadas (**100,00 %**).
- **Tasa de error (`http_req_failed`):** **0,00 %** (`0 / 5.102`).
- **Latencia promedio:** `198,19 ms` · **Mediana:** `97,81 ms` · **p90:** `337,32 ms`.
- **Percentil 95 (`p95`):** **`468,63 ms`** (cumple holgadamente `< 1.000 ms`).
