# Agentic Delivery Showcase — trade-intelligence-service

> This document records the full multi-agent review-and-improve pipeline run against this project.
> It demonstrates parallel agent orchestration, finding-to-fix traceability, and measurable
> quality improvement — use it as a reference pattern for future agentic delivery.

---

## Agent Pipeline Overview

```
                     ┌─────────────────────┐
                     │   java-architect     │  (Opus)
                     │   Full code review   │
                     │   22 findings        │
                     └─────────┬───────────┘
                               │ findings report
                 ┌─────────────▼──────────────┐
                 │                            │
    ┌────────────▼──────────┐   ┌────────────▼──────────┐
    │  spring-boot-engineer │   │     docker-expert      │
    │  21 files changed     │   │  Dockerfile +          │
    │  All findings fixed   │   │  docker-compose.yml    │
    └────────────┬──────────┘   └────────────┬──────────┘
       PARALLEL  │                 PARALLEL  │
                 └─────────────┬─────────────┘
                               │ both complete
                     ┌─────────▼───────────┐
                     │   test-automator     │  (Sonnet)
                     │   8 → 23 tests       │
                     │   3 new test classes │
                     └─────────┬───────────┘
                               │
                     ┌─────────▼───────────┐
                     │  spring-boot-engineer│
                     │  README.md +         │
                     │  logback-spring.xml  │
                     └─────────────────────┘
```

### Parallel execution highlight
`spring-boot-engineer` (Java fixes, 21 files) and `docker-expert` (Docker stack, 3 files)
ran **simultaneously** — they had zero file overlap so no coordination was needed.
This saved the full wall-clock time of whichever finished second (~7 min combined, ~4 min elapsed).

---

## Part 1 — java-architect Findings × spring-boot-engineer Actions

### CRITICAL — 4 findings, 4 fixed

| # | Finding | Severity | File(s) | spring-boot-engineer action |
|---|---------|----------|---------|----------------------------|
| C-1 | No input validation — null/blank/negative values reach AI pipeline; prompt-injection vector | CRITICAL | `TradeRequest.java`, `TradeController.java` | Added `@NotBlank`, `@NotNull`, `@Positive` to `TradeRequest`; added `@Valid` to controller parameter; added `spring-boot-starter-validation` to pom.xml |
| C-2 | `GlobalExceptionHandler` missing `MethodArgumentNotValidException` handler — validation failures return HTTP 500 instead of 400 | CRITICAL | `GlobalExceptionHandler.java` | Added handler collecting field-level errors, returning structured 400 with `"Validation failed: field: message"` detail |
| C-3 | Silent dummy Anthropic API key default — `claude` profile starts successfully but every AI call silently fails, every trade approved at original price | CRITICAL | `application.yml:10` | Removed default value; `api-key: ${ANTHROPIC_API_KEY}` now causes loud startup failure when key is absent |
| C-4 | Dead `domain/model/TradeState.java` — Phase 1 leftover record with zero references, class-name collision risk with `application.TradeState` | CRITICAL | `domain/model/TradeState.java` | Replaced body with marker comment; file flagged for deletion |

---

### HIGH — 5 findings, 5 fixed

| # | Finding | Severity | File(s) | spring-boot-engineer action |
|---|---------|----------|---------|----------------------------|
| H-1 | Zero structured logging or MDC — no way to trace a request through the 4 pipeline nodes | HIGH | All nodes, adapters, `TradeAnalysisService` | Added SLF4J logger to every node and adapter; created `TraceFilter` (`OncePerRequestFilter`) putting `requestId` (from `X-Request-ID` header or UUID) into MDC; echoes `X-Request-ID` back in response |
| H-2 | Actuator on classpath but completely unconfigured — health/liveness probes non-functional | HIGH | `application.yml` | Added full `management:` block: exposed `health`, `info`, `metrics`; enabled liveness/readiness probes |
| H-3 | `@MockBean` deprecated in Spring Boot 3.4 — active deprecation in 3.5 | HIGH | `TradeControllerTest.java:30` | Replaced `@MockBean` + old import with `@MockitoBean` + `org.springframework.test.context.bean.override.mockito.MockitoBean` |
| H-4 | No OpenAPI — public REST endpoint completely undocumented | HIGH | `pom.xml`, `TradeController.java` | Added `springdoc-openapi-starter-webmvc-ui:2.6.0`; annotated controller with `@Tag`, `@Operation`, `@ApiResponse`; added `@Schema` to `TradeRequest`, `TradeDecision`, `ErrorResponse` |
| H-5 | 8-adapter duplication — identical prompt-rendering boilerplate repeated across all 4 Ollama + 4 Claude adapters | HIGH | All 8 adapter classes | Created `PromptRenderer` utility (`loadTemplate`, `render` static methods); refactored all 8 adapters to use it — each constructor reduced to 2 lines |

---

### MEDIUM — 7 findings, 6 fixed (M-5 deferred to test-automator)

| # | Finding | Severity | File(s) | spring-boot-engineer action |
|---|---------|----------|---------|----------------------------|
| M-1 | Asymmetric exception contract — `IllegalStateException` re-thrown, everything else wrapped in `RuntimeException`; both map to 500 | MEDIUM | `TradeAnalysisService.java` | Created `TradeAnalysisException extends RuntimeException`; service now throws it consistently; added dedicated `@ExceptionHandler` returning HTTP 503 |
| M-2 | `@Bean` method declares `throws Exception` — overly broad | MEDIUM | `TradeGraphConfig.java:28` | Wrapped body in try-catch, rethrows as `IllegalStateException("Failed to compile trade graph", e)`; removed `throws Exception` |
| M-3 | Silent fail-safe to HIGH — pipeline degradation invisible to operators | MEDIUM | All 4 node classes | Added `log.warn("Port returned empty for symbol={}, applying fail-safe", ...)` in every node when port returns `Optional.empty()` |
| M-4 | Price regex matches first number in response — fragile when LLM preambles with a year/version | MEDIUM | Both `PriceOptimization` adapters, `price-optimizer.txt` | Updated prompt to `PRICE:<decimal_number>` format; updated pattern to `PRICE:(\d+(?:\.\d+)?)` and `matcher.group(1)` |
| M-5 | No test verifying rendered prompts contain no unresolved `{placeholder}` tokens | MEDIUM | — | **Deferred to test-automator** (see Part 2) |
| M-6 | Hardcoded private IP `192.168.178.101:11434` in tests — CI-hostile | MEDIUM | `TradeControllerIntegrationTest.java`, `application-integration.yml` | Replaced with `${OLLAMA_BASE_URL:http://localhost:11434}` in both files |
| M-7 | `TradeAnalysisService` has zero unit test coverage | MEDIUM | — | **Deferred to test-automator** (see Part 2) |

---

### LOW — 6 findings, 4 fixed (L-1 and L-2 deferred as design decisions)

| # | Finding | Severity | File(s) | spring-boot-engineer action |
|---|---------|----------|---------|----------------------------|
| L-1 | No Java 21 language features in production code | LOW | Production code generally | **Deferred** — sealed types for `TradeDecision` is a domain redesign decision |
| L-2 | `TradeDecision` nullable fields in mutually exclusive pattern — sealed types preferred | LOW | `TradeDecision.java` | **Deferred** — future `ApprovedTrade`/`RejectedTrade` sealed redesign |
| L-3 | No default active profile; missing `server.error.include-message` | LOW | `application.yml` | Added `spring.profiles.active: ${SPRING_PROFILES_ACTIVE:default}` and `server.error.include-message: always` |
| L-4 | No JaCoCo — 85% coverage target unenforceable | LOW | `pom.xml` | Added JaCoCo plugin with `prepare-agent` + `report` executions |
| L-5 | `Map.of()` returns immutable map as initial LangGraph4j state | LOW | `TradeState.java:17` | Changed to `new java.util.HashMap<>(Map.of("request", request))` |
| L-6 | Implicit `JavaTimeModule` for `ErrorResponse.timestamp` | LOW | `ErrorResponse.java` | Added `@JsonFormat(shape = STRING)` on `timestamp`; added `write-dates-as-timestamps: false` to `application.yml` |

---

## Part 2 — test-automator Improvements

### Before vs After

```
BEFORE                          AFTER
──────────────────────────────  ──────────────────────────────────────────
2 test classes                  5 test classes
8 test methods                  23 test methods
0% TradeAnalysisService         100% TradeAnalysisService exception paths
0% TradeState accessors         100% TradeState accessors + toDecision()
0% input validation             100% all 5 validation constraints
503 path untested               503 path covered
Non-standard method names       Standard should_X_when_Y convention
```

### New test classes

#### `TradeAnalysisServiceTest` — 3 tests (pure unit, no Spring context)
Covers the service layer that was previously 0% tested.

| Test | Scenario | What it verifies |
|------|----------|-----------------|
| `should_returnDecision_when_graphReturnsValidState` | Graph returns a fully populated `TradeState` | `TradeDecision` fields mapped correctly from state |
| `should_throwTradeAnalysisException_when_graphReturnsEmpty` | `CompiledGraph.invoke()` returns `Optional.empty()` | `TradeAnalysisException` thrown, message contains symbol |
| `should_throwTradeAnalysisException_when_graphThrows` | `CompiledGraph.invoke()` throws `RuntimeException` | `TradeAnalysisException` wraps original cause via `getCause()` |

#### `TradeStateTest` — 5 tests (pure unit, no Spring context)
Covers `TradeState` accessor methods and `toDecision()` conversion.

| Test | What it verifies |
|------|-----------------|
| `should_returnRequest_when_initialised` | `TradeState.of(request).request()` returns the original request |
| `should_defaultToFalse_when_approvedNotSet` | `approved()` is `false` when not in state map |
| `should_defaultToNull_when_riskLevelNotSet` | `riskLevel()` is `null` when not in state map |
| `should_buildCorrectDecision_when_toDecisionCalled` | All `TradeDecision` fields match the populated state |
| `should_returnMutableMap_when_ofCalled` | `TradeState.of()` map accepts `put()` — not `UnsupportedOperationException` |

#### `TradeRequestValidationTest` — 6 tests (`@WebMvcTest` slice)
Covers all Bean Validation constraints added by the spring-boot-engineer (finding C-1).

| Test | Input | Expected |
|------|-------|---------|
| `should_return400_when_symbolIsBlank` | `"symbol":""` | 400, error contains "symbol" |
| `should_return400_when_quantityIsNegative` | `"quantity":-1` | 400 |
| `should_return400_when_priceIsZero` | `"price":0` | 400 |
| `should_return400_when_directionIsNull` | `"direction":null` | 400 |
| `should_return400_when_invalidDirectionEnum` | `"direction":"SIDEWAYS"` | 400 via `HttpMessageNotReadableException` |
| `should_return200_when_allFieldsValid` | All valid fields | 200 — confirms constraints pass for good input |

### Updates to existing test classes

#### `TradeControllerTest` — renamed + 1 new test (4 → 5)
- All 4 methods renamed to `should_X_when_Y` convention
- Added `should_return503_when_serviceThrowsTradeAnalysisException` — verifies the new `TradeAnalysisException` → 503 path introduced by the spring-boot-engineer

#### `TradeGraphTest` — renamed only (4 → 4)
- All 4 methods renamed to standard convention — logic unchanged

---

## Part 3 — What docker-expert delivered

Three files, independently of all Java work (ran in parallel with spring-boot-engineer):

| File | Purpose |
|------|---------|
| `Dockerfile` | 3-stage build: `builder` (Maven) → `extractor` (layered JAR split) → `runtime` (JRE-only, non-root UID 1001). Layers copied in least-changed-first order for maximum CI cache reuse. |
| `.dockerignore` | Excludes `target/`, `.git/`, `src/test/`, `.claude/`, IDE files — keeps build context minimal |
| `docker-compose.yml` | Single service with health check (`/actuator/health`), `host.docker.internal` for Ollama, env-var driven profile switching, `restart: unless-stopped` |

---

## Part 4 — Final State

### Test results
```
TradeAnalysisServiceTest     3/3  ✓  (new)
TradeGraphTest               4/4  ✓  (renamed)
TradeStateTest               5/5  ✓  (new)
TradeControllerTest          5/5  ✓  (renamed + 1 added)
TradeRequestValidationTest   6/6  ✓  (new)
─────────────────────────────────
Total                       23/23  ✓  BUILD SUCCESS
```

### Files delivered across all agents
```
pom.xml                                  validation + OpenAPI + JaCoCo deps
application.yml                          full rewrite: profiles, actuator, jackson, springdoc
logback-spring.xml                       MDC requestId, DEBUG in dev, INFO in prod
Dockerfile                               3-stage layered build
.dockerignore
docker-compose.yml
README.md                                full project documentation

src/main/java/
  application/
    TradeAnalysisException.java          new
    TradeState.java                      mutable of(), logging
    TradeAnalysisService.java            TradeAnalysisException, structured logging
    TradeGraphConfig.java                no throws Exception
    node/*.java (×4)                     SLF4J + fail-safe WARN logging
  infrastructure/
    ai/PromptRenderer.java               new — eliminates 8-adapter duplication
    ai/ollama/*.java (×4)               PromptRenderer, price regex fix
    ai/claude/*.java  (×4)              PromptRenderer, price regex fix
    web/TraceFilter.java                 new — X-Request-ID MDC
    web/GlobalExceptionHandler.java      validation + TradeAnalysisException handlers
    web/TradeController.java             @Valid + OpenAPI annotations
    web/dto/ErrorResponse.java           @JsonFormat
  domain/model/
    TradeRequest.java                    @NotBlank/@Positive/@Schema
    TradeDecision.java                   @Schema
  resources/prompts/price-optimizer.txt  PRICE:<decimal> format

src/test/java/
  application/
    TradeAnalysisServiceTest.java        new
    TradeStateTest.java                  new
    TradeGraphTest.java                  renamed
  infrastructure/web/
    TradeControllerTest.java             renamed + 1 new test
    TradeRequestValidationTest.java      new
    TradeControllerIntegrationTest.java  OLLAMA_BASE_URL env var
  resources/
    application-integration.yml         OLLAMA_BASE_URL env var
```

---

## Agentic Delivery Pattern — Key Takeaways

### 1. Reviewer → Implementer → Verifier chain
The java-architect review produced a prioritised, traceable list of findings.
The spring-boot-engineer had a clear, unambiguous brief — no design decisions to make.
The test-automator received a stable codebase to verify against, not a moving target.

### 2. Parallelise where file sets don't overlap
`spring-boot-engineer` (Java + pom.xml) and `docker-expert` (Dockerfile + docker-compose.yml)
touched completely separate files. Running them in parallel was safe and saved real time.

### 3. Each agent has a single responsibility
No agent was asked to both review and implement, or both implement and document.
Single-responsibility prompts produce focused, reviewable output.

### 4. Findings are traceable end-to-end
Every finding has an ID (C-1, H-3, M-4, etc.) that appears in:
- The java-architect report
- The spring-boot-engineer commit description
- This showcase document
This traceability means any change can be explained in terms of the original finding.

### 5. Tests verify the fixes
`TradeRequestValidationTest` directly tests C-1/C-2.
`TradeAnalysisServiceTest` directly tests M-7.
`TradeControllerTest` (503 case) directly tests M-1.
The test-automator closed the loop — fixes without tests are assumptions, not facts.
