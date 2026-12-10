# Modelo de Amenazas STRIDE — Servicio de Solicitudes de Credito

## 1. Diagrama de Flujo de Datos (DFD) y Fronteras de Confianza

```mermaid
flowchart LR
    Cliente["Asesor / Canal Digital<br/>(Actor Externo)"]

    subgraph TB1["Frontera 1: Perimetro / Borde (NGINX / WAF + ALB)"]
        Proxy["Reverse Proxy / API Gateway<br/>(TLS + Rate Limit)"]
    end

    subgraph TB2["Frontera 2: Zona de Aplicacion (Contenedores Sin Estado)"]
        Web["Adaptador REST<br/>SolicitudController + GlobalExceptionHandler"]
        Core["Nucleo Hexagonal<br/>SolicitudCreditoService + CalculadoraCuota"]
        Adapters["Adaptadores de Salida<br/>BuroHttpAdapter / SarlaftAdapter / JpaAdapter"]
    end

    subgraph TB3["Frontera 3: Datos Internos"]
        DB[("PostgreSQL Dedicada<br/>solicitudes_credito")]
        Logs["Logs Centralizados<br/>(PII Enmascarado)"]
    end

    subgraph TB4["Frontera 4: Proveedores Externos"]
        Buro["Central de Riesgo (Buro)"]
        SARLAFT["Servicio Listas Restrictivas SARLAFT"]
    end

    Cliente -->|"HTTPS POST/GET /api/solicitudes"| Proxy
    Proxy -->|"HTTP interno"| Web
    Web -->|"RadicarSolicitudCommand"| Core
    Core -->|"Consulta/Persistencia"| Adapters
    Adapters -->|"JDBC (TLS / Credenciales por Env)"| DB
    Web -->|"Eventos sin PII"| Logs
    Adapters -->|"HTTPS + Timeout 2s + Circuit Breaker"| Buro
    Adapters -->|"HTTPS + Timeout 1s"| SARLAFT
```

## 2. Matriz de Amenazas STRIDE y Trazabilidad a Controles

| ID | Categoria STRIDE | Elemento / Flujo | Amenaza concreta | Severidad | Control implementado en codigo / infra | Verificacion |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **T1** | **S**poofing (Suplantacion) | `Cliente -> Proxy -> Web` | Radicacion fraudulenta suplantando canales internos o enumerando IDs secuenciales de solicitudes. | Alta | Uso de `UUID v4` no predecibles en `SolicitudCredito.nueva(...)` para impedir enumeracion IDOR; autenticacion mTLS/JWT en API Gateway AWS (WAF + Cognito/OIDC en arquitectura objetivo). | `CasosAceptacionTest`, `SolicitudControllerIT` |
| **T2** | **T**ampering (Manipulacion) | `Payload JSON -> SolicitudRequest` | Alteracion de montos negativos, plazos nulos, caracteres maliciosos en documento o inyeccion SQL. | Alta | Validacion en dos capas (R6): Bean Validation (`@NotNull`, `@Pattern`, `@DecimalMin`, `@Min`) en `SolicitudRequest` (`400`); reglas de negocio en `SolicitudCreditoService` (`422`); JPA parametrizado (`SpringDataSolicitudRepository`). | `SolicitudControllerIT` (casos 400 y 422) |
| **T3** | **T**ampering (Manipulacion) | `Repositorio / Configuracion` | Modificacion maliciosa de reglas o inyeccion de dependencias de infraestructura en el nucleo de negocio. | Media | Reglas de arquitectura **ArchUnit** bloqueando dependencias de Spring/JPA en `domain` y `application`, mas rama `main` protegida con PR y CI obligatorio. | `ReglasArquitecturaTest` |
| **T4** | **R**epudiation (Repudio) | `SolicitudCreditoService -> DB` | Negacion de radicacion o alteracion posterior de la cuota/motivo calculado. | Media | Registro inmutable de `id`, `estado`, `cuotaCalculada`, `motivo` y `fechaCreacion` (UTC `Instant.now()`) en PostgreSQL con esquema Flyway `V1`. | `SolicitudPersistenceAdapterIT` |
| **T5** | **I**nformation Disclosure | `Logs y Respuestas de Error` | Exposicion de numero de documento, ingresos, egresos o stack traces en logs o respuestas HTTP (hallazgo de auditoria previo). | **Critica** | Enmascaramiento obligatorio via `LogMasker.enmascararDocumento(...)` (`***1001`); `SolicitudResponse` omite documento, ingresos y egresos; `GlobalExceptionHandler` oculta detalles internos en `500`. | `LogMaskerTest`, logs de `SolicitudControllerIT` |
| **T6** | **I**nformation Disclosure | `Codigo fuente y Contenedores` | Credenciales de base de datos o llaves API en archivos de configuracion (`application.yml`) o Git. | **Critica** | Eliminacion total de secretos en repo; variables de entorno (`${DB_PASSWORD:}`); escaneo automatico **Gitleaks** en CI y ejecucion del contenedor con usuario no root (`appuser`). | `.gitleaks.toml`, `.github/workflows/ci-devsecops.yml`, `Dockerfile` |
| **T7** | **D**enial of Service | `Adapters -> Buro` | Degradacion del buro (>2 s) bloquea todos los hilos del servidor durante la feria (trafico 6x), tumbando el servicio. | **Critica** | Timeout HTTP estricto de 2.000 ms + **Circuit Breaker (Resilience4j)** en `ConsultaBuroHttpAdapter` con fallback seguro a `EN_REVISION` y 2+ replicas sin estado tras NGINX. | `ConsultaBuroHttpAdapterIT` (timeout y circuito abierto) |
| **T8** | **D**enial of Service | `Cliente -> NGINX / Web` | Rafagas masivas de peticiones sobre `POST /api/solicitudes` saturan CPU/BD. | Alta | Balanceo sin estado entre replicas, pool HikariCP acotado, y en arquitectura objetivo AWS WAF con Rate Limiting por IP y Auto Scaling en ECS Fargate. | `k6/load-test.js`, `nginx/nginx.conf` |
| **T9** | **E**levation of Privilege | `Evasion de listas SARLAFT` | Un solicitante en listas restrictivas logra saltar validacion y aprobarse si falla o se omite el chequeo. | **Critica** | Evaluacion obligatoria de `ConsultaListasRestrictivasPort` **antes** del calculo de cuota y consulta al buro; Regla 6 garantiza que nunca se aprueba sin puntaje valido. | `CasosAceptacionTest.casoE_*`, `casoF_*` |
| **T10** | **E**levation of Privilege / Supply Chain | `Dependencias Maven / Imagen Docker` | Vulnerabilidades CVE criticas en librerias transitivas o imagen base de contenedor. | Alta | Escaneo **Trivy** sobre sistema de archivos (SCA) e imagen Docker bloqueando el pipeline ante severidad `CRITICAL`/`HIGH`; imagen `eclipse-temurin:17-jre-alpine` sin root. | `.github/workflows/ci-devsecops.yml`, `Dockerfile` |

## 3. Brechas Residuales para Salida a Produccion
Antes de exponer el servicio a trafico real de asociados en AWS, deben activarse los controles perimetrales de produccion definidos en la arquitectura objetivo:
1. Autenticacion y autorizacion de canales (JWT/OIDC o mTLS entre API Gateway y microservicios).
2. Cifrado en transito TLS 1.3 obligatorio hacia PostgreSQL RDS y proveedores externos (Buro / SARLAFT).
3. Rotacion automatica de credenciales en **AWS Secrets Manager** y cifrado KMS en reposo en RDS y logs.
