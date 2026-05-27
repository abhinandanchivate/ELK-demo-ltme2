# Spring Boot 4 + ELK + Brave Distributed Tracing

Two microservices demonstrating **end-to-end distributed tracing** and
**centralised structured logging** using:

| Layer | Technology |
|---|---|
| Framework | Spring Boot **4.0.1** / Spring Framework **7.0.x** |
| Tracing | **Micrometer Tracing + Brave bridge** (no Zipkin server) |
| Log format | **LogstashEncoder** → structured JSON |
| Log pipeline | **Logstash** TCP input → **Elasticsearch** → **Kibana** |
| Java | **21** (Spring Boot 4 minimum: Java 17) |

---

## Architecture

```
┌──────────────────────────────────────────────────────────────────────┐
│  Browser / curl                                                       │
│       │  POST /api/orders                                            │
│       ▼                                                              │
│  ┌─────────────────────┐   HTTP (B3 trace headers)                  │
│  │   order-service      │ ─────────────────────────►  ┌─────────────────────┐
│  │   :8080              │                              │  inventory-service  │
│  │                      │ ◄─────────────────────────  │  :8081              │
│  └──────────┬───────────┘   StockResponse              └──────────┬──────────┘
│             │ JSON logs (TCP)                                      │ JSON logs (TCP)
│             ▼                                                      ▼
│  ┌──────────────────────────────────────────────────────────────────┐
│  │                    Logstash :5044                                 │
│  │  (json_lines codec → enrich → index by service+date)             │
│  └────────────────────────────┬─────────────────────────────────────┘
│                               │
│                               ▼
│                   Elasticsearch :9200
│                               │
│                               ▼
│                      Kibana :5601
└──────────────────────────────────────────────────────────────────────┘
```

**Trace propagation:**
- Brave injects `traceId` / `spanId` into each thread's MDC automatically.
- `LogstashEncoder` promotes MDC entries to top-level JSON fields.
- The **same `traceId`** appears in logs from both services for a single request.
- In Kibana, filter `traceId : "abc123"` to see the full call chain.

---

## Key Spring Boot 4 dependency changes

Spring Boot 4 modularised its observability layer. The relevant new names:

```xml
<!-- SB3 name (gone) → SB4 name -->
<!-- spring-boot-tracing → spring-boot-micrometer-tracing          -->
<!-- (new Brave sub-module) spring-boot-micrometer-tracing-brave    -->

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-micrometer-tracing-brave</artifactId>
    <!-- version managed by Spring Boot BOM -->
</dependency>
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>
```

> ⚠️ **No Zipkin reporter** is added intentionally. Traces live only in the
> MDC / logs. If you want a Zipkin UI, add `spring-boot-starter-zipkin` and
> a `management.tracing.export.zipkin.endpoint` property.

---

## Quick start

```bash
# 1. Clone / unzip the project
cd springboot-elk

# 2. Start everything (first run pulls ~1.5 GB of images)
docker compose up --build

# 3. Wait for all services to be healthy (~90 s on first boot)
docker compose ps

# 4. Place a test order
curl -s -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":"PROD-001","quantity":3}' | jq

# Expected: {"orderId":"…","status":"ACCEPTED","message":"…"}

# Low-stock test
curl -s -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":"PROD-002","quantity":10}' | jq

# Expected: {"orderId":"…","status":"REJECTED","message":"Insufficient stock…"}

# 5. Open Kibana
open http://localhost:5601
```

---

## Kibana setup (first time)

1. Go to **Stack Management → Index Management** — confirm `order-service-*` and
   `inventory-service-*` indices exist.
2. **Stack Management → Data Views** → **Create data view**:
   - Name: `spring-boot-*`
   - Index pattern: `*-service-*`
   - Timestamp: `@timestamp`
3. Go to **Discover** → select `spring-boot-*`.
4. Filter by `traceId` to correlate logs across both services:
   ```
   traceId : "<paste traceId from order-service response headers or logs>"
   ```

---

## Endpoints

| Service | Endpoint | Description |
|---|---|---|
| order-service | `POST /api/orders` | Place an order |
| order-service | `GET /api/orders/health-check` | Simple ping |
| order-service | `GET /actuator/health` | Spring Boot health |
| inventory-service | `GET /api/inventory/{productId}?quantity=N` | Stock check |
| inventory-service | `GET /actuator/health` | Spring Boot health |
| Kibana | `http://localhost:5601` | Log visualisation |
| Elasticsearch | `http://localhost:9200` | Raw ES API |

---

## Apply Elasticsearch index template (optional but recommended)

```bash
curl -X PUT "http://localhost:9200/_index_template/spring-boot-logs" \
  -H "Content-Type: application/json" \
  -d @elk-config/index-template.json
```

This ensures `traceId` and `spanId` are stored as `keyword` (exact-match
searchable) rather than full-text.

---

## Stopping

```bash
docker compose down          # keep Elasticsearch data
docker compose down -v       # also remove ES volume
```

---

## Project structure

```
springboot-elk/
├── pom.xml                          ← parent BOM (Spring Boot 4.0.1)
├── docker-compose.yml
├── elk-config/
│   ├── logstash.conf                ← TCP → ES pipeline
│   └── index-template.json          ← ES keyword mapping for traceId/spanId
├── order-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/orderservice/
│       │   ├── OrderServiceApplication.java
│       │   ├── config/RestClientConfig.java    ← instrumented RestClient bean
│       │   ├── client/InventoryClient.java     ← outbound HTTP with trace propagation
│       │   ├── controller/OrderController.java
│       │   └── service/OrderService.java       ← @Observed span
│       └── resources/
│           ├── application.yml
│           └── logback-spring.xml              ← LogstashTcpSocketAppender
└── inventory-service/
    ├── Dockerfile
    ├── pom.xml
    └── src/main/
        ├── java/com/example/inventoryservice/
        │   ├── InventoryServiceApplication.java
        │   ├── controller/InventoryController.java
        │   └── service/InventoryService.java   ← @Observed span, in-memory stock
        └── resources/
            ├── application.yml
            └── logback-spring.xml
```
