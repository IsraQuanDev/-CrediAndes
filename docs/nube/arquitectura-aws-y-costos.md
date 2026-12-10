# Arquitectura Objetivo en AWS, Estrategia 7 R y Estimacion de Costos

## 1. Diagrama de Arquitectura Objetivo en AWS (Region `us-east-1` / Multi-AZ)

```mermaid
flowchart TB
    Users["Asociados y Asesores CrediAndes"] --> R53["Amazon Route 53 + AWS WAF"]
    R53 --> ALB["Application Load Balancer<br/>(Multi-AZ + TLS 1.3)"]

    subgraph VPC["Amazon VPC (Subredes Publicas y Privadas en 2 AZ)"]
        ALB -->|"Subred Privada"| ECS["Amazon ECS Fargate<br/>solicitudes-credito<br/>Auto Scaling: 2 a 8 tareas"]
        ECS -->|"Subred Datos Privada"| RDS[("Amazon RDS PostgreSQL<br/>Multi-AZ + Cifrado KMS")]
        ECS -->|"EventBridge / SQS"| Async["Bus de Eventos<br/>(Fases 2-4: Desembolso/Cartera)"]
    end

    ECS -->|"VPC Endpoints"| SM["AWS Secrets Manager"]
    ECS -->|"Logs enmascarados / Metricas"| CW["Amazon CloudWatch"]
    ECS -->|"NAT Gateway -> HTTPS"| Buro["Central de Riesgo (Buro) & SARLAFT"]
    ECR["Amazon ECR + Inspector"] -.->|"Imagenes escaneadas"| ECS
```

**Principios de diseno:**
- **Alta disponibilidad:** minimo 2 tareas ECS Fargate distribuidas en 2 Zonas de Disponibilidad (AZ) + RDS PostgreSQL Multi-AZ con failover automatico.
- **Seguridad:** subredes privadas sin IP publica para computo y BD, AWS WAF en el borde, KMS para cifrado en reposo, Secrets Manager para rotacion de credenciales y roles IAM de minimo privilegio.
- **Escalabilidad elastica:** durante la feria anual de credito (trafico 6x), Application Auto Scaling escala de 2 tareas base hasta 8 tareas en < 90 segundos segun CPU (>60%) o peticiones por objetivo ALB.

---

## 2. Estrategia 7 R por Componente de CrediAndes

| Componente actual | Estrategia 7 R | Justificacion tecnica y de negocio |
| :--- | :--- | :--- |
| **Originacion / Radicacion de Creditos** | **Refactor (Re-architect)** | Es el cuello de botella critico en feria 6x y concentra deuda tecnica. Se reconstruye en arquitectura hexagonal stateless (ECS Fargate) como primer paso Strangler Fig. |
| **Adaptadores a Buro y Listas SARLAFT** | **Refactor** | Se aislan tras puertos de dominio con timeout estricto de 2 s y Circuit Breaker (Resilience4j) para eliminar bloqueos de hilos. |
| **Hoja de Calculo Manual de Tasas (Riesgo)** | **Replace / Refactor** | Riesgo operativo alto y despliegues de 6 semanas; se reemplaza por configuracion parametrizada auditada y versionada en servicio/BD (Fase 2). |
| **Base de Datos Oracle Compartida (6 apps)** | **Refactor (desacople) + Replatform** | Se extrae cada dominio a su propia BD administrada (RDS PostgreSQL) para eliminar licencias Oracle y acoplamiento de esquemas. |
| **Desembolso y Cartera (Java EE)** | **Replatform -> Refactor progresivo** | En transicion se empaqueta en contenedores/ECS si es necesario liberar datacenter pronto, para luego refactorizarse a microservicios orientados a eventos (Fases 2-3). |
| **Cobranza** | **Retain (temporal) -> Refactor** | Bajo cambio inmediato; se mantiene en el monolito durante Fases 1-2 tras el proxy Strangler Fig y se migra en Fase 4. |
| **Servidores Fisicos Datacenter Propio** | **Retire** | Se decomisan al completar Fase 4, eliminando CAPEX de renovacion de hardware y riesgo de falla fisica. |

---

## 3. Estimacion de Costo Mensual (Normal vs Feria Anual de Credito 6x)

Estimacion de referencia en region **US East (N. Virginia, `us-east-1`)** bajo precios publicos On-Demand de AWS para el servicio modernizado de solicitudes (Fase 1 en produccion).

### Escenario A: Operacion Normal (2 tareas Fargate permanentes, Multi-AZ)

| Servicio AWS | Especificacion | Costo mensual estimado (USD) |
| :--- | :--- | ---: |
| **Amazon ECS Fargate** | 2 tareas x 0.5 vCPU x 1 GB RAM x 730 h/mes | \$35.50 |
| **Amazon RDS PostgreSQL** | `db.t4g.medium` Multi-AZ (2 vCPU, 4 GB RAM) + 50 GB gp3 + backups | \$115.00 |
| **Application Load Balancer** | 1 ALB + LCU moderado (~2-3 LCU) | \$32.00 |
| **AWS WAF** | Web ACL + 3 grupos de reglas administradas + 5M req/mes | \$14.00 |
| **NAT Gateway (2 AZ)** | 2 NAT Gateways + ~100 GB procesados (buro/SARLAFT) | \$70.00 |
| **CloudWatch + Secrets Manager + ECR** | Logs (~15 GB), metricas, 2 secretos, imagenes (<10 GB) | \$15.00 |
| **Total Operacion Normal** | | **~\$281.50 USD / mes** |

### Escenario B: Mes de Feria Anual de Credito (Trafico 6x con Auto Scaling a 8 tareas)

Durante la feria anual (asumiendo pico de 6x trafico sostenido durante 15 dias del mes y escalamiento elastico de 2 a 8 tareas ECS + lectura intensiva en RDS):

| Servicio AWS | Ajuste en Feria 6x | Costo mensual estimado (USD) |
| :--- | :--- | ---: |
| **Amazon ECS Fargate** | 2 tareas base (15 dias) + 8 tareas pico (15 dias) x 0.5 vCPU / 1 GB | \$88.75 |
| **Amazon RDS PostgreSQL** | Upgrade temporal o `db.m6g.large` Multi-AZ (2 vCPU, 8 GB RAM) + IOPS gp3 | \$265.00 |
| **Application Load Balancer** | 1 ALB + 15 LCU por trafico 6x | \$68.00 |
| **AWS WAF** | 30M peticiones inspeccionadas | \$29.00 |
| **NAT Gateway (2 AZ)** | ~450 GB procesados hacia buro/SARLAFT | \$86.00 |
| **CloudWatch + Secrets Manager + ECR** | ~50 GB de logs y metricas de alta frecuencia | \$33.00 |
| **Total Mes de Feria (6x)** | | **~\$569.75 USD / mes** |

> [!NOTE]
> **Optimizacion de costos:** En operacion normal, el costo base ronda **\$281.50 USD/mes** y solo sube durante los dias de feria (**~\$569.75 USD/mes**) gracias al autoescalamiento de Fargate, evitando pagar todo el ano por capacidad sobredimensionada de servidores fisicos y licencias Oracle.

### Enlace y Parametros de AWS Pricing Calculator
- **Estimacion oficial publicada:** https://calculator.aws/#/estimate?id=16406b5e3383dfe4bedf4fa892fb66f6ba755db5

Para reproducir o ajustar esta estimacion directamente en [AWS Pricing Calculator](https://calculator.aws/):
1. **Region:** `US East (N. Virginia) us-east-1`.
2. **Amazon ECS on AWS Fargate:** Operating system `Linux`, Architecture `x86` o `ARM64` (`-20%` adicional con Graviton), `Number of tasks = 2` (Normal) / `8` (Feria), `0.5 vCPU`, `1 GB Memory`, `20 GB Ephemeral Storage`.
3. **Amazon RDS for PostgreSQL:** `Multi-AZ`, `db.t4g.medium` (Normal) / `db.m6g.large` (Feria), `Storage = 50 GB GP3`, `Backup = 50 GB`.
4. **Elastic Load Balancing (ALB):** `1 ALB`, `Processed bytes = 50 GB` (Normal) / `300 GB` (Feria).
5. **AWS WAF:** `1 Web ACL`, `3 Managed Rules`, `5M` / `30M` requests.
6. **VPC NAT Gateway:** `2 NAT Gateways` (alta disponibilidad Multi-AZ), `100 GB` / `450 GB` data processed.
