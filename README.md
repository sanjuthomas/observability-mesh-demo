# Petstore Observability Demo

A reactive **Petstore** workload wired into an Observability Mesh–style stack: OpenTelemetry Collector, Prometheus, Grafana, and the OpenSLO catalog (author + provisioner).

Use it to explore HTTP SLIs/SLOs end to end — from application metrics through the collector into Prometheus recording rules and Grafana dashboards.

## Architecture

```mermaid
flowchart TB
  subgraph Clients
    UI["Swagger / API clients"]
    LOAD["load-petstore.py"]
  end

  subgraph Workload["Workload"]
    PET["petstore-service<br/>Spring WebFlux :9099"]
    MONGO[(MongoDB :27018)]
    PET --- MONGO
  end

  subgraph Telemetry["Telemetry pipeline"]
    OTEL["otel-collector<br/>OTLP :4317/:4318<br/>Prom exporter :8889"]
    PROM["Prometheus :9092"]
    GRAF["Grafana :3000"]
  end

  subgraph SLO["OpenSLO catalog bundle"]
    AUTHOR["slo-author :9090"]
    PROV["slo-provisioner :9097"]
    PG[(Postgres :5433)]
    AUTHOR --- PG
    PROV --- PG
  end

  UI --> PET
  LOAD --> PET

  PET -->|"OTLP metrics"| OTEL
  OTEL -->|"scrape /actuator/prometheus"| PET
  PROM -->|"scrape :8889"| OTEL
  PROM -.->|"optional direct scrape"| PET
  GRAF -->|"PromQL / dashboards"| PROM

  AUTHOR -->|"OpenSLO docs"| PG
  PROV -->|"compile Sloth rules<br/>+ reload"| PROM
```

**Two planes**

| Plane | Flow |
|-------|------|
| **Metrics** | Petstore → Collector (OTLP + scrape) → Prometheus → Grafana |
| **SLO control** | Author OpenSLO in catalog → Provisioner compiles Sloth rules → Prometheus evaluates burn/budget → Grafana SLO dashboard |

Host ports and service roles are listed in [Services & ports](#services--ports).

## Prerequisites

- Docker Desktop (or compatible Engine + Compose)
- ~4 GB RAM free for the full stack
- On **Apple Silicon**, the SLO catalog image runs under `platform: linux/amd64` (amd64-only publish today)

## Quick start

```bash
docker compose up -d --build
```

Wait until Petstore is healthy, then open the links below.

```bash
docker compose ps
docker compose logs -f petstore otel-collector
```

Stop and remove containers (volumes kept):

```bash
docker compose down
```

Reset catalog/metrics data as well:

```bash
docker compose down -v
```

## Services & ports

| Service | Host port | Purpose |
|---------|-----------|---------|
| Petstore API / Swagger | [9099](http://localhost:9099/swagger-ui.html) | Classic pet CRUD API |
| Petstore Prometheus | [9099/actuator/prometheus](http://localhost:9099/actuator/prometheus) | App-native scrape endpoint |
| OTel Collector (OTLP) | 4317 (gRPC), 4318 (HTTP) | Metrics ingest from the app |
| OTel Collector (Prom) | [8889/metrics](http://localhost:8889/metrics) | Re-exported metrics for Prometheus |
| Prometheus | [9092](http://localhost:9092) | TSDB, targets, Sloth rules |
| Grafana | [3000](http://localhost:3000) | Dashboards (`admin` / `admin`) |
| SLO author | [9090/ui](http://localhost:9090/ui/) | Author / browse OpenSLO docs |
| SLO provisioner | [9097/ui](http://localhost:9097/ui/) | Provision status + generated rules |
| MongoDB | 27018 | Petstore database (`petstore`) |
| Postgres (catalog) | 5433 | OpenSLO document store |

## Dashboards

Grafana folder **Petstore** (anonymous viewer enabled):

| Dashboard | UID | What it shows |
|-----------|-----|----------------|
| [Petstore SLO Overview](http://localhost:3000/d/petstore-slo-overview) | `petstore-slo-overview` | Sloth burn rate, error budget, SLI ratios |
| [Petstore HTTP SLIs](http://localhost:3000/d/petstore-http-slis) | `petstore-http-slis` | Raw request rate, success ratio, latency percentiles |

![Petstore SLO Overview dashboard](docs/images/petstore-slo-overview.png)

Prometheus targets should show both `otel-collector` and `petstore-direct` as **UP**:  
http://localhost:9092/targets

## SLOs

Three OpenSLO documents are seeded (`postgres/seed-slos.sql`) and auto-provisioned by the catalog. All use a **30-day rolling** window and a **99.99%** target.

| SLO | Intent | PromQL idea |
|-----|--------|-------------|
| `petstore-http-success-30d` | Requests succeed | non-5xx / total |
| `petstore-mutating-latency-50ms-30d` | POST/PUT/DELETE fast | histogram `le="0.05"` / mutating total |
| `petstore-get-latency-25ms-30d` | GET fast | histogram `le="0.025"` / GET total |

Check provisioner status (**ACTIVE**): http://localhost:9097/ui/

> **Note:** Availability treats **non-5xx** as good. Client-visible 404s from concurrent delete/update races do **not** burn that error budget.

## Generate traffic

```bash
# 2,500 of each method (10k total)
python3 scripts/load-petstore.py --per-method 2500 --workers 40

# Heavier load
python3 scripts/load-petstore.py --per-method 10000 --workers 48
```

The script prints per-method `ok` / `err` counts. Those `err` values are **client-side** (non-2xx for PUT, etc.), not necessarily SLO failures.

## Application

| Item | Detail |
|------|--------|
| Stack | Java 21, Spring Boot 4.1, WebFlux |
| Persistence | MongoDB (reactive Spring Data) |
| Metrics | Micrometer Prometheus + OTLP |
| Package | `com.observabilitymesh.petstore` |
| API | `/api/v3/pet`, `/api/v3/store` |

Histogram SLO buckets (25ms, 50ms, …) are configured in `src/main/resources/application.yml` so latency SLIs can use exact `le` boundaries.

### Local run (app only)

```bash
# Needs MongoDB, e.g. the Compose mongo on 27018:
export SPRING_MONGODB_URI=mongodb://localhost:27018/petstore
./mvnw spring-boot:run
```

OTLP export is off by default locally. In Compose it is enabled against `otel-collector:4318`.

### Tests

```bash
./mvnw verify
```

JaCoCo enforces ≥80% instruction/branch/line coverage (aligned with Observability Mesh AGENTS.md).

## Project layout

```text
.
├── docker-compose.yml          # Full demo stack
├── Dockerfile                  # Petstore image
├── otel-collector-config.yaml  # Scrape Petstore + OTLP → :8889
├── prometheus/prometheus.yml   # Scrapes collector (+ direct fallback)
├── postgres/seed-slos.sql      # OpenSLO SLI/SLO seed
├── grafana/                    # Datasource + dashboards
├── scripts/load-petstore.py    # Traffic generator
└── src/                        # Petstore service
```

## Metrics path (detail)

1. Petstore records `http.server.requests` (Micrometer) with histograms.
2. Collector **scrapes** `/actuator/prometheus` and also accepts **OTLP** pushes.
3. Collector exposes combined series on `:8889/metrics`.
4. Prometheus scrapes the collector (primary) and optionally Petstore directly.
5. Sloth rules from the provisioner evaluate SLI error ratios and burn rates.
6. Grafana reads Prometheus for SLO and HTTP dashboards.

Useful series:

| Metric | Role |
|--------|------|
| `http_server_requests_seconds_count` | Request volume / availability |
| `http_server_requests_seconds_bucket` | Latency SLI numerator (`le`) |
| `slo:sli_error:ratio_rate5m` | Sloth short-window error ratio |
| `slo:current_burn_rate:ratio` | Current burn vs budget |
| `slo:period_error_budget_remaining:ratio` | Remaining 30d budget |

## Troubleshooting

| Symptom | What to check |
|---------|----------------|
| Petstore unhealthy | `docker compose logs petstore` — Mongo connectivity |
| Collector target down | http://localhost:8889/metrics and collector logs |
| Empty SLO gauges | Need scrape history; generate traffic, wait 1–2 evaluation intervals |
| Port already in use | Host ports listed above — stop conflicting processes |
| Catalog create via API fails with UUID error | Known image quirk; use `postgres/seed-slos.sql` or the author UI path that works for your image version |
| Apple Silicon pull error for catalog | Compose already sets `platform: linux/amd64` |

## Related

- Observability Mesh guidance: [AGENTS.md](https://github.com/sanjuthomas/observability-mesh/blob/main/AGENTS.md)
- SLO catalog image: [sanjuthomas/observability-mesh-slo-catalog](https://hub.docker.com/r/sanjuthomas/observability-mesh-slo-catalog)
