# CrediAndes — Servicio de Solicitudes de Microcredito (`solicitudes-credito`)

Primer paso de modernizacion bajo estrategia **Strangler Fig** para CrediAndes: microservicio hexagonal sin estado en **Java 17 + Spring Boot 3.3.5**, seguro, probado con TDD, cobertura y mutacion, y preparado para escalar horizontalmente y desplegar en AWS.

---

## Estructura del Proyecto

- `src/main/java/com/crediandes/solicitudes/domain`: Entidades, objetos de valor, excepciones de negocio, calculadora de cuota (`2,1 %` mes vencido) y puertos `in`/`out` (Java puro, sin Spring ni JPA).
- `src/main/java/com/crediandes/solicitudes/application`: Caso de uso `SolicitudCreditoService` con orquestacion de las 6 reglas de negocio.
- `src/main/java/com/crediandes/solicitudes/infrastructure`:
  - `adapter/in/web`: `SolicitudController` (`POST /api/solicitudes`, `GET /api/solicitudes/{id}`), validacion de forma (`400`) y `GlobalExceptionHandler` (`422` para reglas de dominio).
  - `adapter/out/persistence`: `SolicitudPersistenceAdapter` + JPA + Flyway (`V1__crear_tabla_solicitudes.sql`).
  - `adapter/out/buro`: `ConsultaBuroHttpAdapter` con timeout estricto de `2000 ms` y **Circuit Breaker Resilience4j** (fallback seguro a `EN_REVISION`).
  - `adapter/out/listas`: `ConsultaListasSarlaftAdapter` para listas restrictivas SARLAFT.
  - `logging/LogMasker`: Enmascaramiento de PII (`numeroDocumento`) en logs.
- `src/test/java`: `ReglasArquitecturaTest` (ArchUnit), pruebas TDD de dominio y los 7 casos de aceptacion (A-G), pruebas de integracion por adaptador (`*IT.java` con WireMock y H2).
- `docker-compose.yml` + `nginx/nginx.conf` + `wiremock/`: Topologia local stateless con 2 replicas detras de NGINX y PostgreSQL compartida.
- `k6/load-test.js`: Prueba de carga a 50 usuarios virtuales (`p95 < 1000 ms`).
- `.github/workflows/ci-devsecops.yml`: Pipeline CI/CD con build, ArchUnit, JaCoCo (>= 80 %), PITest (>= 70 %), Gitleaks, Trivy FS (SCA) y Trivy sobre imagen Docker.

---

## Verificacion Local (Maven, ArchUnit, JaCoCo y PITest)

```bash
# Ejecutar pruebas unitarias, ArchUnit, pruebas de integracion (*IT) y verificacion JaCoCo (>= 80%)
mvn verify

# Ejecutar pruebas de mutacion PITest sobre dominio y aplicacion (>= 70%)
mvn org.pitest:pitest-maven:mutationCoverage
```

### Resultados verificados en este repositorio
- **Pruebas unitarias y ArchUnit (`surefire`):** 30 pruebas ejecutadas, 0 fallos.
- **Pruebas de integracion (`failsafe`):** 12 pruebas ejecutadas, 0 fallos (`SolicitudControllerIT`, `ConsultaBuroHttpAdapterIT`, `ConsultaListasSarlaftAdapterIT`, `SolicitudPersistenceAdapterIT`).
- **Cobertura JaCoCo (`domain` y `application`):** 100 % de lineas cubiertas (98/98; check >= 80 % en verde).
- **Mutacion PITest (`domain` y `application`):** 91 % de puntaje de mutacion (48/53 mutantes eliminados; umbral >= 70 % en verde).
- **Prueba de carga `k6` (2 replicas + NGINX + PostgreSQL):** `5.102` peticiones (`102,10 req/s`), **0,00 % errores**, **`p(95) = 468,63 ms`** (< `1.000 ms`).

---

## Ejecucion con 2 Replicas + NGINX + PostgreSQL y Demo en Vivo

```bash
# Levantar PostgreSQL, WireMock (buro/SARLAFT), 2 replicas de la app y balanceador NGINX en :8080
docker compose up -d --build
```

### Comandos `curl` para los casos de demo (A, E y F)

- **Caso A (`APROBADA`, cuota `285424`):**
```bash
curl -s -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"CC","numeroDocumento":"1001001","monto":3000000,"plazoMeses":12,"ingresosMensuales":4500000,"egresosMensuales":1800000}'
```

- **Caso E (`RECHAZADA` por listas restrictivas SARLAFT, sin consultar buro):**
```bash
curl -s -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"CC","numeroDocumento":"1001005","monto":3000000,"plazoMeses":12,"ingresosMensuales":4500000,"egresosMensuales":1800000}'
```

- **Caso F (`EN_REVISION` por timeout >2 s del buro, cuota `285424`):**
```bash
curl -s -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"CC","numeroDocumento":"1001006","monto":3000000,"plazoMeses":12,"ingresosMensuales":4500000,"egresosMensuales":1800000}'
```

- **Prueba de carga k6 (50 VUs, p95 < 1 s):**
```bash
docker run --rm --network softwarearchitecturecloud_default -e BASE_URL=http://nginx -v "${PWD}/k6:/scripts" grafana/k6 run /scripts/load-test.js
```

---

## Documentacion de Arquitectura, Seguridad y Consultoria

- [Documento de Consultoria (8 secciones)](docs/consultoria/documento-consultoria-crediandes.md)
- [Diagramas C4 (Niveles 1 a 3)](docs/arquitectura/c4-diagramas.md)
- [Registro de Deuda Tecnica y Plan Strangler Fig](docs/arquitectura/registro-deuda-tecnica-y-strangler-fig.md)
- [ADR-0001: Arquitectura Hexagonal](docs/adr/0001-arquitectura-hexagonal.md)
- [ADR-0002: Timeout 2s y Resiliencia en Buro](docs/adr/0002-manejo-timeout-y-resiliencia-buro.md)
- [ADR-0003: Persistencia Dedicada y Desacople de Oracle](docs/adr/0003-estrategia-persistencia-y-desacoplamiento-oracle.md)
- [ADR-0004: Estrategia Strangler Fig](docs/adr/0004-estrategia-migracion-strangler-fig.md)
- [Modelo de Amenazas STRIDE](docs/seguridad/modelo-amenazas-stride.md)
- [Arquitectura Objetivo AWS, 7R y Costos](docs/nube/arquitectura-aws-y-costos.md) · [AWS Pricing Calculator](https://calculator.aws/#/estimate?id=16406b5e3383dfe4bedf4fa892fb66f6ba755db5)
- [Guia de Escalabilidad y k6](docs/escalabilidad/guia-y-metricas-k6.md)
- [Reglas de Proteccion de Rama `main`](docs/devsecops/proteccion-main.md)

---

## Declaracion de Uso de Inteligencia Artificial (R12)

En cumplimiento del requisito **R12**, declaramos de forma transparente el uso de herramientas de Inteligencia Artificial generativa durante la elaboracion de este proyecto:

1. **Herramienta y proposito:** Se utilizo un asistente de IA generativa como apoyo para acelerar el scaffolding del proyecto Maven, la redaccion inicial de pruebas TDD/frontera, la configuracion de infraestructura declarativa (Dockerfile, Compose, GitHub Actions, k6) y la estructuracion de documentos tecnicos (ADR, STRIDE, C4, estimacion AWS y consultoria).
2. **Revision critica y validacion humana/automatizada:**
   - Se verifico matematicamente de forma independiente la formula de cuota fija al `2,1 %` mes vencido contra los 7 casos de aceptacion (A-G).
   - Se ajustaron decisiones criticas detectadas durante la revision: eliminacion de cualquier valor por defecto de contrasena en `application.yml`, resolucion de colisiones de importacion en pruebas con WireMock, uso estricto de `BigDecimal` sin redondeo prematuro en capacidad de pago y separacion explicita entre errores de forma (`400`) y reglas de dominio (`422`).
   - Todo el codigo fue compilado y verificado localmente mediante **ArchUnit**, **JUnit 5** (`mvn verify`), **JaCoCo** (100 % lineas en dominio/aplicacion), **PITest** (91 % mutacion) y prueba de carga **k6** en Docker Compose (`p95 = 468,63 ms`, 0 % errores), sin aceptar codigo no probado ni delegar decisiones arquitectonicas sin analisis de trade-offs reales.
3. **Limites identificados:** La IA no sustituye la ejecucion en entorno cloud real ni la auditoria humana; el despliegue sandbox en AWS y la revision de seguridad organizacional requieren ejecucion con credenciales AWS autorizadas.
