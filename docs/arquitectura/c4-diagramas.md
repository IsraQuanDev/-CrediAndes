# Diagramas de Arquitectura C4 (Niveles 1 a 3)

## Nivel 1: Contexto del Sistema

```mermaid
flowchart TB
    Asociado["Asociado / Asesor CrediAndes<br/>(Persona)"]
    Riesgo["Analista de Riesgo<br/>(Persona)"]

    Sistema["Servicio de Solicitudes de Credito<br/>(CrediAndes Modernizado)<br/>Radica y evalua solicitudes bajo 6 reglas de negocio"]

    Monolito["Monolito Legado Java EE<br/>(Desembolso, Cartera, Cobranza)"]
    SARLAFT["Listas Restrictivas SARLAFT<br/>(Sistema Externo)"]
    Buro["Central de Riesgo / Buro<br/>(Sistema Externo)"]

    Asociado -->|"Radica y consulta solicitud (HTTPS/JSON)"| Sistema
    Riesgo -->|"Revisa solicitudes EN_REVISION"| Sistema
    Sistema -->|"Verifica reporte antes de evaluar"| SARLAFT
    Sistema -->|"Consulta puntaje crediticio (timeout 2s)"| Buro
    Monolito -.->|"Consulta estado de solicitudes aprobadas (Strangler Fig)"| Sistema
```

## Nivel 2: Contenedores

```mermaid
flowchart LR
    Cliente["Canal Web / Asesor"] -->|"HTTPS :8080"| NGINX["NGINX Load Balancer<br/>(Reverse Proxy / Strangler Router)"]

    subgraph Cluster["Replicas Sin Estado (Docker / ECS Fargate)"]
        App1["solicitudes-app-1<br/>Spring Boot 3 + Java 17"]
        App2["solicitudes-app-2<br/>Spring Boot 3 + Java 17"]
    end

    DB[("PostgreSQL 16<br/>BD Dedicada + Flyway")]
    Buro["Central de Riesgo<br/>(HTTP / WireMock)"]
    Listas["Servicio SARLAFT<br/>(HTTP / Lista)"]

    NGINX -->|"Round-Robin"| App1
    NGINX -->|"Round-Robin"| App2
    App1 -->|"JPA / JDBC"| DB
    App2 -->|"JPA / JDBC"| DB
    App1 -->|"HTTP + Resilience4j CB"| Buro
    App2 -->|"HTTP + Resilience4j CB"| Buro
    App1 -->|"HTTP"| Listas
    App2 -->|"HTTP"| Listas
```

## Nivel 3: Componentes del Servicio `solicitudes-credito` (Hexagonal)

```mermaid
flowchart TB
    subgraph InfraIn["infrastructure.adapter.in.web"]
        Ctrl["SolicitudController<br/>(POST/GET + LogMasker)"]
        ExHandler["GlobalExceptionHandler<br/>(400 / 422 / 500)"]
    end

    subgraph PortsIn["domain.port.in"]
        UseCases["RadicarSolicitudUseCase<br/>ConsultarSolicitudUseCase"]
    end

    subgraph App["application.service"]
        Svc["SolicitudCreditoService<br/>(Orquestacion de las 6 reglas)"]
    end

    subgraph Domain["domain.model & domain.service"]
        Calc["CalculadoraCuota<br/>(Anualidad 2.1% MV + Tope 30%)"]
        Entity["SolicitudCredito / EstadoSolicitud / ResultadoBuro"]
    end

    subgraph PortsOut["domain.port.out"]
        PortListas["ConsultaListasRestrictivasPort"]
        PortBuro["ConsultaBuroPort"]
        PortRepo["SolicitudRepositoryPort"]
    end

    subgraph InfraOut["infrastructure.adapter.out"]
        AdListas["ConsultaListasSarlaftAdapter"]
        AdBuro["ConsultaBuroHttpAdapter<br/>(Timeout 2s + Circuit Breaker)"]
        AdRepo["SolicitudPersistenceAdapter<br/>(Spring Data JPA + Flyway)"]
    end

    Ctrl --> UseCases
    UseCases -.-> Svc
    Svc --> Calc
    Svc --> Entity
    Svc --> PortListas
    Svc --> PortBuro
    Svc --> PortRepo
    PortListas -.-> AdListas
    PortBuro -.-> AdBuro
    PortRepo -.-> AdRepo
```
