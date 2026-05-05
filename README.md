# trade-intelligence-service

## Overview

`trade-intelligence-service` is a Spring Boot 3.5 / Java 21 microservice that applies a multi-step AI pipeline to incoming trade requests and returns a structured trade decision. The pipeline is orchestrated by LangGraph4j 1.5.8 and backed by Spring AI 1.0.0: a trade request first passes through a market analysis node that produces a natural-language market summary, then a risk assessment node that classifies the request as LOW, MEDIUM, or HIGH risk. LOW and MEDIUM risk trades proceed to a price optimisation node that suggests an improved execution price; HIGH risk trades are routed to a rejection node that generates a human-readable rejection reason. All AI calls are abstracted behind port interfaces, allowing the service to run with a local Ollama instance (default profile) or Anthropic Claude (claude profile) without changing any business logic.

---

## Architecture

### Hexagonal (Ports & Adapters) Layers

```
┌─────────────────────────────────────────────────────────────────┐
│  infrastructure                                                 │
│                                                                 │
│  ┌──────────────────────┐   ┌──────────────────────────────┐   │
│  │  web                 │   │  ai                          │   │
│  │  TradeController     │   │  ollama/  (profile=default)  │   │
│  │  GlobalExceptionHandler│  │  claude/  (profile=claude)   │   │
│  │  TraceFilter         │   │  PromptRenderer              │   │
│  └──────────┬───────────┘   └──────────────┬───────────────┘   │
│             │                               │                   │
└─────────────┼───────────────────────────────┼───────────────────┘
              │ calls                         │ implements
┌─────────────▼───────────────────────────────▼───────────────────┐
│  application                                                    │
│                                                                 │
│  TradeAnalysisService   TradeGraphConfig   TradeState           │
│  node/MarketAnalyzerNode  node/RiskAssessorNode                 │
│  node/PriceOptimizerNode  node/RejectionNode                    │
└─────────────────────────────┬───────────────────────────────────┘
                              │ uses
┌─────────────────────────────▼───────────────────────────────────┐
│  domain                                                         │
│                                                                 │
│  model/  TradeRequest  TradeDecision  RiskLevel  TradeDirection │
│  port/   MarketAnalysisPort  RiskAssessmentPort                 │
│          PriceOptimizationPort  RejectionPort                   │
└─────────────────────────────────────────────────────────────────┘
```

- **domain** — Pure Java records, enums, and port interfaces. No framework dependencies.
- **application** — LangGraph4j graph wiring (`TradeGraphConfig`), graph nodes, `TradeState` (extends `AgentState`), and the `TradeAnalysisService` that invokes the graph.
- **infrastructure** — Spring MVC controllers, servlet filters, and Spring AI adapter implementations that satisfy the domain ports.

### LangGraph4j Pipeline

```
         ┌───────┐
         │ START │
         └───┬───┘
             │
   ┌─────────▼──────────┐
   │  MarketAnalyzerNode │  Produces a 2-3 sentence market summary
   └─────────┬──────────┘
             │
   ┌─────────▼──────────┐
   │   RiskAssessorNode  │  Classifies risk: LOW / MEDIUM / HIGH
   └─────────┬──────────┘
             │
      ┌──────┴──────┐
      │             │
   HIGH          LOW or MEDIUM
      │             │
┌─────▼──────┐  ┌───▼────────────┐
│RejectionNode│  │PriceOptimizerNode│  approved=true, PRICE:<value>
└─────┬──────┘  └───┬────────────┘
      │             │
      └──────┬──────┘
             │
          ┌──▼──┐
          │ END │
          └─────┘
```

---

## Prerequisites

| Requirement | Version / Notes |
|---|---|
| Java | 21 (LTS) |
| Maven | 3.9+ |
| Ollama | Any recent version — [install guide](https://ollama.com/download). Pull the model with `ollama pull gemma4:e4b` |
| Anthropic API key | Required only for the `claude` profile |

---

## Quick Start

### 1. Clone the repository

```bash
git clone https://github.com/your-org/trade-intelligence-service.git
cd trade-intelligence-service
```

### 2. Set environment variables

See the full [Environment Variables](#environment-variables) table below. At minimum, confirm Ollama is running and the model is available:

```bash
ollama pull gemma4:e4b
ollama serve          # if not already running as a system service
```

### 3. Run with Ollama (default profile)

```bash
mvn spring-boot:run
```

The service starts on `http://localhost:8080`.

### 4. Run with Claude (claude profile)

```bash
export ANTHROPIC_API_KEY=sk-ant-...
mvn spring-boot:run -Dspring-boot.run.profiles=claude
```

### 5. Test the endpoint

```bash
curl -s -X POST http://localhost:8080/trades/analyze \
  -H "Content-Type: application/json" \
  -d '{
    "symbol": "AAPL",
    "direction": "BUY",
    "quantity": 100,
    "price": 145.00
  }' | jq .
```

Expected (approved trade):

```json
{
  "approved": true,
  "riskLevel": "LOW",
  "marketSummary": "Apple Inc. is trading near its 52-week high...",
  "suggestedPrice": 144.85,
  "rejectionReason": null
}
```

---

## Environment Variables

| Variable | Description | Default | Required |
|---|---|---|---|
| `OLLAMA_BASE_URL` | Base URL of the Ollama server | `http://localhost:11434` | No (default profile) |
| `OLLAMA_MODEL` | Ollama model name to use | `gemma4:e4b` | No |
| `ANTHROPIC_API_KEY` | Anthropic API key | — | Yes (claude profile only) |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (`default` or `claude`) | `default` | No |

---

## API Reference

### `POST /trades/analyze`

Submits a trade request to the AI pipeline and returns a trade decision.

#### Request body — `TradeRequest`

```json
{
  "symbol":    "AAPL",
  "direction": "BUY",
  "quantity":  100,
  "price":     145.00
}
```

| Field | Type | Constraints | Description |
|---|---|---|---|
| `symbol` | `string` | Not blank | Ticker symbol, e.g. `AAPL`, `MSFT` |
| `direction` | `string` (enum) | `BUY` or `SELL` | Trade direction |
| `quantity` | `integer` | Must be > 0 | Number of shares/units |
| `price` | `number` | Must be > 0 | Requested execution price |

#### Response body — `TradeDecision`

```json
{
  "approved":        true,
  "riskLevel":       "LOW",
  "marketSummary":   "Apple Inc. continues to show strong momentum...",
  "suggestedPrice":  144.85,
  "rejectionReason": null
}
```

| Field | Type | Description |
|---|---|---|
| `approved` | `boolean` | `true` if the trade was approved by the pipeline |
| `riskLevel` | `string` (enum) | Assessed risk: `LOW`, `MEDIUM`, or `HIGH` |
| `marketSummary` | `string` | Brief market context produced by the analysis node |
| `suggestedPrice` | `number` | AI-optimised execution price; `0` when the trade is rejected |
| `rejectionReason` | `string` or `null` | Human-readable rejection reason; `null` when approved |

#### Error responses

| Status | Condition | Response body |
|---|---|---|
| `400 Bad Request` | Validation failure (blank symbol, non-positive quantity/price, invalid direction) | `{"error": "Validation failed: ...", "timestamp": "..."}` |
| `400 Bad Request` | Malformed JSON or unrecognised enum value | `{"error": "Invalid request body: ...", "timestamp": "..."}` |
| `503 Service Unavailable` | AI pipeline failed or returned no result | `{"error": "AI pipeline unavailable: ...", "timestamp": "..."}` |

#### Full example

```bash
# Approved trade (LOW risk)
curl -s -X POST http://localhost:8080/trades/analyze \
  -H "Content-Type: application/json" \
  -H "X-Request-ID: my-trace-id-001" \
  -d '{"symbol":"MSFT","direction":"BUY","quantity":50,"price":320.00}' | jq .

# Likely rejected trade (large speculative position)
curl -s -X POST http://localhost:8080/trades/analyze \
  -H "Content-Type: application/json" \
  -d '{"symbol":"TSLA","direction":"BUY","quantity":5000,"price":280.00}' | jq .
```

---

## Running with Docker

### 1. Build the image

```bash
docker build -t trade-intelligence-service .
```

The Dockerfile uses a three-stage build (Maven builder → layer extractor → minimal JRE runtime) and runs the application as a non-root user.

### 2. Run with Docker Compose

```bash
docker compose up
```

The compose file expects Ollama to be running on the host machine (not containerised).

- **Docker Desktop (Windows / macOS):** `host.docker.internal` resolves to the host automatically — no configuration needed.
- **Linux Docker:** `host.docker.internal` is not available by default. Override `OLLAMA_BASE_URL` with your host's LAN IP or bridge gateway:

```bash
OLLAMA_BASE_URL=http://192.168.1.100:11434 docker compose up
```

### 3. Run with the Claude profile via Docker Compose

```bash
SPRING_PROFILES_ACTIVE=claude ANTHROPIC_API_KEY=sk-ant-... docker compose up
```

---

## Running Tests

```bash
# Unit tests only — no running Ollama required
mvn test

# All tests including integration tests — requires a running Ollama instance
OLLAMA_BASE_URL=http://your-ollama-host:11434 mvn verify
```

The Maven Surefire plugin excludes `@Tag("integration")` tests from `mvn test`. The Failsafe plugin runs only `@Tag("integration")` tests during `mvn verify`. JaCoCo generates a coverage report to `target/site/jacoco/` after `mvn test`.

---

## AI Profiles

| Profile | AI Provider | Required Config | Notes |
|---|---|---|---|
| `default` | Ollama (local) | `OLLAMA_BASE_URL`, `OLLAMA_MODEL` | No API key needed; model must be pulled before starting |
| `claude` | Anthropic Claude | `ANTHROPIC_API_KEY` | Uses `claude-sonnet-4-6` model; network access to `api.anthropic.com` required |

Each pipeline node has two adapter implementations — one annotated `@Profile("default")` backed by `OllamaChatModel`, and one annotated `@Profile("claude")` backed by `AnthropicChatModel`. Spring activates exactly one set at startup based on the active profile.

---

## Project Structure

```
trade-intelligence-service/
├── src/
│   ├── main/
│   │   ├── java/com/tradeintelligence/
│   │   │   ├── TradeIntelligenceServiceApplication.java   # Spring Boot entry point
│   │   │   ├── domain/
│   │   │   │   ├── model/                                 # Pure domain types (records, enums)
│   │   │   │   │   ├── TradeRequest.java                  # Validated inbound request
│   │   │   │   │   ├── TradeDecision.java                 # Pipeline output record
│   │   │   │   │   ├── RiskLevel.java                     # Enum: LOW / MEDIUM / HIGH
│   │   │   │   │   └── TradeDirection.java                # Enum: BUY / SELL
│   │   │   │   └── port/                                  # Driven-side port interfaces
│   │   │   │       ├── MarketAnalysisPort.java
│   │   │   │       ├── RiskAssessmentPort.java
│   │   │   │       ├── PriceOptimizationPort.java
│   │   │   │       └── RejectionPort.java
│   │   │   ├── application/
│   │   │   │   ├── TradeAnalysisService.java              # Invokes the compiled LangGraph4j graph
│   │   │   │   ├── TradeAnalysisException.java            # Pipeline failure signal
│   │   │   │   ├── TradeGraphConfig.java                  # @Configuration: wires and compiles graph
│   │   │   │   ├── TradeState.java                        # AgentState subclass (graph state carrier)
│   │   │   │   └── node/                                  # LangGraph4j NodeAction implementations
│   │   │   │       ├── MarketAnalyzerNode.java
│   │   │   │       ├── RiskAssessorNode.java
│   │   │   │       ├── PriceOptimizerNode.java
│   │   │   │       └── RejectionNode.java
│   │   │   └── infrastructure/
│   │   │       ├── web/                                   # Driving-side adapters (HTTP)
│   │   │       │   ├── TradeController.java               # POST /trades/analyze
│   │   │       │   ├── GlobalExceptionHandler.java        # @RestControllerAdvice
│   │   │       │   ├── TraceFilter.java                   # X-Request-ID MDC propagation
│   │   │       │   └── dto/ErrorResponse.java             # Uniform error body
│   │   │       └── ai/                                    # Driven-side AI adapters
│   │   │           ├── PromptRenderer.java                # Loads and renders prompt templates
│   │   │           ├── ollama/                            # @Profile("default") implementations
│   │   │           │   ├── OllamaMarketAnalysisAdapter.java
│   │   │           │   ├── OllamaRiskAssessmentAdapter.java
│   │   │           │   ├── OllamaPriceOptimizationAdapter.java
│   │   │           │   └── OllamaRejectionAdapter.java
│   │   │           └── claude/                            # @Profile("claude") implementations
│   │   │               ├── ClaudeMarketAnalysisAdapter.java
│   │   │               ├── ClaudeRiskAssessmentAdapter.java
│   │   │               ├── ClaudePriceOptimizationAdapter.java
│   │   │               └── ClaudeRejectionAdapter.java
│   │   └── resources/
│   │       ├── application.yml                            # Application configuration
│   │       ├── logback-spring.xml                         # Logging configuration
│   │       └── prompts/                                   # Editable prompt templates
│   │           ├── market-analyzer.txt
│   │           ├── risk-assessor.txt
│   │           ├── price-optimizer.txt
│   │           └── rejection.txt
│   └── test/
│       └── java/com/tradeintelligence/
│           ├── application/
│           │   ├── TradeAnalysisServiceTest.java          # Service unit tests (mocked graph)
│           │   ├── TradeGraphTest.java                    # Graph wiring tests (mocked ports)
│           │   └── TradeStateTest.java                    # TradeState unit tests
│           └── infrastructure/web/
│               ├── TradeControllerTest.java               # MockMvc slice tests
│               ├── TradeRequestValidationTest.java        # Bean validation tests
│               └── TradeControllerIntegrationTest.java    # @Tag("integration") — needs Ollama
├── Dockerfile                                             # Three-stage, non-root runtime image
├── docker-compose.yml                                     # Local development compose stack
└── pom.xml                                                # Maven build descriptor
```

---

## Prompt Templates

Prompt templates live in `src/main/resources/prompts/` and are loaded at startup by `PromptRenderer`. Because they are plain text files on the classpath, they can be customised without recompiling — just rebuild the Docker image or replace them in the classpath if using exploded layout.

| Template | Used by | Purpose |
|---|---|---|
| `market-analyzer.txt` | `MarketAnalyzerNode` | Asks the AI for a 2-3 sentence market summary given symbol, direction, quantity, and price |
| `risk-assessor.txt` | `RiskAssessorNode` | Asks the AI to classify risk as `LOW`, `MEDIUM`, or `HIGH` (one-word response) given trade parameters and market summary |
| `price-optimizer.txt` | `PriceOptimizerNode` | Asks the AI for an optimal execution price in `PRICE:<decimal>` format, considering bid-ask spread and market impact |
| `rejection.txt` | `RejectionNode` | Asks the AI to write a single sentence explaining why the HIGH-risk trade is being rejected |

Template variables are rendered using Spring AI's `PromptTemplate` and follow the `{variableName}` placeholder syntax.

---

## Observability

### Health and metrics

| Endpoint | Description |
|---|---|
| `GET /actuator/health` | Liveness and readiness probes (Kubernetes-compatible) |
| `GET /actuator/metrics` | Micrometer metrics (JVM, HTTP server, custom) |
| `GET /actuator/info` | Application info |

### Request tracing

Every request is assigned a unique trace identifier. The `TraceFilter` reads the `X-Request-ID` request header and, if absent, generates a UUID. The identifier is stored in the SLF4J MDC under the `requestId` key and echoed back in the `X-Request-ID` response header. The `logback-spring.xml` console pattern includes `%X{requestId}` so every log line for a request can be correlated.

To propagate your own trace ID:

```bash
curl -H "X-Request-ID: my-correlation-id-42" \
     -X POST http://localhost:8080/trades/analyze ...
```

### OpenAPI / Swagger UI

Interactive API documentation is available at:

```
http://localhost:8080/swagger-ui.html
```

The raw OpenAPI spec is served at `/api-docs`.
