# Log Monitoring System

A production-grade log monitoring and observability platform built with Spring Boot, Docker, Elasticsearch, Kibana, and Kafka. Designed to collect, ship, store, search, and visualize logs from distributed services in real time.

---

## Architecture

```
Spring Boot App (JSON logs via Logback)
        │
        ▼
   Filebeat (log shipper)
        │
        ▼
  Apache Kafka (message queue — decouples producers from consumers)
        │
        ▼
Spring Kafka Consumer ──► Elasticsearch (full-text search + storage)
                                  │
                          ┌───────┴────────┐
                          ▼                ▼
                        Kibana         REST API
                    (dashboards)   (custom queries)
                          │
                          ▼
              Alertmanager / Webhook Alerts
               (Slack, email, PagerDuty)
```

---
## DASHBOARD
![alt text](Dashboard.png)

## GRAFANA DASHBOARD
![alt text](/Docs/Grafana.png)

## Tech Stack

| Layer | Technology | Purpose |
|-------|-----------|---------|
| Application | Spring Boot 3.x | Main service, log generation |
| Logging | Logback + Logstash Encoder | Structured JSON log output |
| Log Shipping | Filebeat | Tails log files, ships to ES |
| Message Queue | Apache Kafka | Decouples log producers from consumers |
| Storage | Elasticsearch 8.x | Indexes and searches logs |
| Visualization | Kibana 8.x | Dashboards and log discovery |
| Metrics | Prometheus + Micrometer | JVM and HTTP metrics |
| Dashboards | Grafana | Metrics visualization and alerting |
| Containerization | Docker + Docker Compose | Runs all services locally |

---

## Key Features

- **Structured JSON logging** — every log line is a JSON object with consistent fields
- **Distributed tracing** — every HTTP request gets a `traceId` (UUID) injected via MDC, flowing through all log lines for that request so you can trace it end-to-end
- **Daily index rotation** — logs stored in daily ES indices (`logs-2024.01.15`) with automatic cleanup after 7 days
- **Real-time log pipeline** — logs flow from app → Filebeat → Kafka → ES in near real-time
- **Kibana dashboards** — log volume over time, log level breakdown, recent error table
- **Alert hooks** — Kafka consumer watches for error spikes and fires webhook notifications

---

## Project Structure

```
log-monitor/
├── src/
│   └── main/java/com/logmonitor/
│       ├── controller/
│       │   └── LogTestController.java      # Test endpoints (/api/hello, /warn, /error)
│       ├── filter/
│       │   └── TraceIdFilter.java          # Injects traceId into every request via MDC
│       └── service/
│           └── LogGeneratorService.java    # Scheduled log generator (every 3s)
├── src/main/resources/
│   └── logback-spring.xml                  # JSON logging config (console + file)
├── setup/
│   └── index-template.json                 # ES index mapping template
├── logs/                                   # Runtime log output (gitignored)
├── filebeat.yml                            # Filebeat config — tails logs/, ships to ES
├── docker-compose.yml                      # Spins up app, ES, Kibana, Filebeat
├── Dockerfile                              # Multi-stage build for the Spring Boot app
└── README.md
```

---

## Getting Started

### Prerequisites

- Docker and Docker Compose installed
- Java 21 (for local development without Docker)
- At least 4GB RAM available for Docker (Elasticsearch is memory-hungry)

### Run everything

```bash
# Clone the repo
git clone https://github.com/ankan-web/log-monitor.git
cd log-monitor

# Fix Filebeat permissions (required on first run)
chmod 644 filebeat.yml

# Build and start all services
docker-compose up --build
```

Services will be available at:

| Service | URL |
|---------|-----|
| Spring Boot App | http://localhost:8080 |
| Elasticsearch | http://localhost:9200 |
| Kibana | http://localhost:5601 |

### Apply the Elasticsearch index template

Run this once after ES is healthy (wait ~30 seconds after startup):

```bash
curl -X PUT "http://localhost:9200/_index_template/logs-template" \
  -H "Content-Type: application/json" \
  -d @setup/index-template.json
```

### Verify logs are flowing

```bash
# Check the index was created
curl "http://localhost:9200/_cat/indices?v"

# Check logs are in Elasticsearch
curl "http://localhost:9200/logs-*/_search?pretty&size=2"
```

---

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/hello` | Logs an INFO message, returns traceId |
| GET | `/api/warn` | Logs a WARN message with exception, returns traceId |
| GET | `/api/error` | Logs an ERROR message with exception, returns traceId |

Each endpoint returns the `traceId` in the response body so you can search for it directly in Kibana.

Example:
```bash
curl http://localhost:8080/api/error
# Response: Error logged! traceId: a3f1c2d4-9b2e-4f1a-8c3d-1e2f3a4b5c6d
```

---

## Log Format

Every log line is structured JSON with consistent fields:

```json
{
  "@timestamp": "2024-01-15T10:23:45.123Z",
  "level": "ERROR",
  "message": "Critical error occurred",
  "logger_name": "com.logmonitor.controller.LogTestController",
  "thread_name": "http-nio-8080-exec-1",
  "traceId": "a3f1c2d4-9b2e-4f1a-8c3d-1e2f3a4b5c6d",
  "app": "log-monitor",
  "env": "local",
  "stack_trace": "java.lang.RuntimeException: something broke badly\n\tat ..."
}
```

---

## Distributed Tracing with traceId

The `TraceIdFilter` intercepts every HTTP request and injects a UUID into the SLF4J MDC context. This means every log statement made during that request automatically includes the same `traceId`.

To trace a single request end-to-end:

1. Hit any endpoint: `curl http://localhost:8080/api/error`
2. Copy the `traceId` from the response
3. In Kibana Discover, search: `traceid: "paste-uuid-here"`
4. See every log line that belongs to that single request

For service-to-service calls, pass the traceId as the `X-Trace-Id` header — the filter will reuse it instead of generating a new one, giving you a trace that spans multiple services.

---

## Kibana Setup

1. Open http://localhost:5601
2. Go to **Stack Management → Data Views → Create data view**
3. Index pattern: `logs-*`
4. Timestamp field: `@timestamp`
5. Save

### Useful Kibana searches

```
# Show only errors
level: ERROR

# Show only logs from the controller
logger_name: "com.logmonitor.controller.LogTestController"

# Trace a specific request
traceid: "your-uuid-here"

# Errors in the last 15 minutes
level: ERROR AND @timestamp > now-15m
```

---

## Elasticsearch Index Mapping

Logs are stored with the following field types to enable efficient search:

| Field | Type | Notes |
|-------|------|-------|
| `@timestamp` | date | Primary sort field |
| `level` | keyword | Exact match (INFO, WARN, ERROR) |
| `message` | text | Full-text search |
| `traceId` | keyword | Exact match for request tracing |
| `app` | keyword | Service identifier |
| `logger_name` | keyword | Class-level filtering |

`keyword` fields support exact matching and aggregations. `text` fields support full-text search with tokenization.

---

## Why Kafka?

Without Kafka, the pipeline is: `App → Filebeat → Elasticsearch`. This means if Elasticsearch goes down, logs are lost.

With Kafka in the middle:
- Logs queue up in Kafka even when ES is down — no data loss
- Multiple consumers can process the same log stream independently (one writes to ES, another checks for anomalies, another streams to alerting)
- Producers and consumers scale independently
- Replay logs from any point in time for debugging

---

## Roadmap

- [ ] Add Kafka to the pipeline (Day 3)
- [ ] Prometheus + Micrometer metrics (Day 4)
- [ ] Grafana dashboards for HTTP and JVM metrics (Day 4)
- [ ] Alertmanager with Slack webhook integration (Day 5)
- [ ] Index lifecycle management — auto-delete indices older than 30 days
- [ ] Multi-service tracing across 2+ Spring Boot apps
- [ ] Anomaly detection — alert when error rate spikes 3x above baseline

---

## Design Decisions

**Why Logstash Encoder instead of plain text logs?**
Plain text logs are impossible to parse reliably at scale. JSON gives every downstream tool (Filebeat, Kafka, Elasticsearch) a structured contract to work with.

**Why daily index rotation?**
Time-based indices (`logs-2024.01.15`) let you delete old data cheaply by just dropping an index, and query recent logs faster by targeting a date range of indices instead of searching everything.

**Why MDC for traceId instead of a tracing library like Zipkin?**
MDC-based correlation is zero-dependency, easy to understand, and sufficient for a single service. It also demonstrates the concept of distributed tracing clearly without the overhead of a full tracing infrastructure.

---

## License

MIT