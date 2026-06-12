# Categories On/Off Feature — Step-by-Step Implementation Plan

## Status: In Planning
## Commit Authorization: Not Authorized
## Specification: docs/adr/ft-categories-on-off/specification.md
## Agent Instructions: use @workflow:new-feature-sdd and @rules:cascade-response-spec

This document provides a detailed, phased implementation plan for the `ft-categories-on-off` feature based on the specification in `docs/adr/ft-categories-on-off/specification.md`. The feature introduces feature-flag-gated card activation/deactivation and per-category enable/disable capabilities using the `feature-gate-middleware` library.

---

## Implementation Phases Overview

### Phase 0: Library Integration & Configuration (Prerequisite/High Priority)
**Objective:** Add `feature-gate-middleware` to `pom.xml`, configure `application.yml`, and validate the Spring Boot auto-configuration wires up correctly.

**Dependencies:** None
**Branch:** `feature/ft-categories-on-off-setup`

### Phase 1: Domain — CategoryStatus & Card Model Extension (High Priority)
**Objective:** Introduce `CategoryStatus` enum and extend the `Card` domain entity to carry per-category status, with all categories defaulting to `ACTIVE`.

**Dependencies:** Phase 0
**Branch:** `feature/ft-categories-on-off-domain`

### Phase 2: Authorization Rule — Category Active Check (High Priority)
**Objective:** Extend `CategoryBalanceChecker` and MEAL fallback logic to skip `INACTIVE` categories and return `CATEGORY_INACTIVE` rejection reason.

**Dependencies:** Phase 1
**Branch:** `feature/ft-categories-on-off-auth-rule`

### Phase 3: REST API — Category Status Endpoint (High Priority)
**Objective:** Implement `PUT /cards/{cardId}/categories/{category}/status` and extend `PUT /cards/{cardId}/status` to support activation, both gated by `FeatureFlagExecutor`.

**Dependencies:** Phase 1, Phase 2
**Branch:** `feature/ft-categories-on-off-endpoints`

### Phase 4: AOP Instrumentation — @WatchFeatureFlag & @HiFeatureFlag (Medium Priority)
**Objective:** Annotate gated endpoint methods with `@WatchFeatureFlag` and `@HiFeatureFlag`, verify Micrometer metrics are recorded.

**Dependencies:** Phase 3
**Branch:** `feature/ft-categories-on-off-aop`

### Phase 5: Integration Tests (High Priority)
**Objective:** End-to-end integration tests covering all facts in the specification, including flag-on/flag-off scenarios, authorization impact, and fallback behavior.

**Dependencies:** Phase 4
**Branch:** `feature/ft-categories-on-off-integration-tests`

---

## Phase 0: Library Integration & Configuration

### 0.1 Add feature-gate-middleware Maven Dependency + GitHub Packages Auth
**Files:** `pom.xml`, `~/.m2/settings.xml`, `.github/workflows/pr-validation.yml`

> **GitHub Packages requires authentication even for read.** `GITHUB_TOKEN` is a built-in GitHub Actions secret — no manual secret configuration needed in the repo.

**Steps:**
1. Add `<repositories>` entry to `pom.xml`:
   ```xml
   <repository>
     <id>github-feature-gate</id>
     <url>https://maven.pkg.github.com/soraiayugulis/feature-gate-middleware</url>
   </repository>
   ```
2. Add dependency `io.featuregate:feature-gate-middleware:0.1.0-SNAPSHOT` to `pom.xml` `<dependencies>`
3. Add server entry to **local** `~/.m2/settings.xml`:
   ```xml
   <server>
     <id>github-feature-gate</id>
     <username>soraiayugulis</username>
     <password>${env.GITHUB_TOKEN}</password>
   </server>
   ```
4. Add `GITHUB_TOKEN` env to the `test` job in `.github/workflows/pr-validation.yml`:
   ```yaml
   - name: Run tests
     run: mvn test
     env:
       GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
   ```
5. Verify `mvn dependency:resolve` resolves locally with `GITHUB_TOKEN` exported
6. Verify project compiles with `mvn compile`

**Tests:**
- Test: Application context loads without `NoClassDefFoundError` on `FeatureFlagExecutor`
- Test: `FakeFeatureFlagClient` overrides SDK bean — context loads without `CONFIGCAT_SDK_KEY`

**Commits:**
- feat(config): add GitHub Packages repository and feature-gate-middleware dependency
- feat(ci): add GITHUB_TOKEN env to pr-validation test job
- docs(config): document local settings.xml auth setup for GitHub Packages

### 0.2 Configure application.yml for Feature Gate
**File:** `src/main/resources/application.yml`

**Steps:**
1. Add `feature-gate.configcat.sdk-key: ${CONFIGCAT_SDK_KEY}` entry
2. Add `feature-gate.watch.enabled: true`
3. Add `feature-gate.hi.enabled: true`
4. Add `CONFIGCAT_SDK_KEY` to `.gitignore` or document as required environment variable
5. Create `application-test.yml` with a test stub configuration (see Phase 0.3)

**Tests:**
- Test: Application starts with `CONFIGCAT_SDK_KEY` environment variable set
- Test: Missing `CONFIGCAT_SDK_KEY` logs a clear startup error

**Commits:**
- feat(config): configure feature-gate properties in application.yml
- docs(config): document CONFIGCAT_SDK_KEY as required environment variable

### 0.3 Create FakeFeatureFlagClient for Tests
**File:** `src/test/java/com/authorizer/infrastructure/featureflag/FakeFeatureFlagClient.java`

> **No ConfigCat account or SDK key required.** `FakeFeatureFlagClient` is a self-contained in-process stub. All tests run fully offline.

**Steps:**
1. Create `FakeFeatureFlagClient` implementing `io.featuregate.core.FeatureFlagClient`
2. Back it with `Map<String, Boolean> flags` initialized to `{"ft-categories-on-off": false}` by default
3. Expose `setFlag(String key, boolean value)` for per-test control
4. Register as `@TestConfiguration @Primary` bean to override `ConfigCatFeatureFlagClient` in Spring context
5. Do **not** set `CONFIGCAT_SDK_KEY` in test environment — `ConfigCatFeatureFlagClient` bean must not be loaded

**Tests:**
- Test: `FakeFeatureFlagClient.isActive("ft-categories-on-off", null)` returns `false` by default
- Test: `setFlag("ft-categories-on-off", true)` changes `FeatureFlagExecutor` behavior in same context
- Test: application context loads without `CONFIGCAT_SDK_KEY` when `FakeFeatureFlagClient` is primary

**Commits:**
- test(infra): add FakeFeatureFlagClient stub implementing FeatureFlagClient
- test(config): register FakeFeatureFlagClient as @Primary in TestConfiguration

---

## Phase 1: Domain — CategoryStatus & Card Model Extension

### 1.1 Implement CategoryStatus Enum
**File:** `src/main/java/com/authorizer/domain/CategoryStatus.java`

**Steps:**
1. Write failing test: `CategoryStatus` has values `ACTIVE` and `INACTIVE`
2. Create `CategoryStatus` enum
3. Make test pass

**Tests:**
- Test: `CategoryStatus.ACTIVE` exists
- Test: `CategoryStatus.INACTIVE` exists
- Test: Enum has exactly 2 values

**Commits:**
- test(domain): add CategoryStatus enum tests
- feat(domain): implement CategoryStatus enum

### 1.2 Extend Card Entity with Per-Category Status
**File:** `src/main/java/com/authorizer/domain/Card.java`

**Steps:**
1. Write failing test: `Card` has `getCategoryStatus(Category)` returning `CategoryStatus.ACTIVE` by default
2. Add `Map<Category, CategoryStatus> categoryStatuses` field to `Card`
3. Populate `categoryStatuses` in constructor, defaulting all entries to `CategoryStatus.ACTIVE`
4. Add `getCategoryStatus(Category category)` returning current status
5. Add `activateCategory(Category category)` setting status to `ACTIVE`
6. Add `deactivateCategory(Category category)` setting status to `INACTIVE`
7. Extend `deactivate()` to cascade: set **all** category statuses to `INACTIVE`
8. Verify `activate()` does **not** restore category statuses (categories stay `INACTIVE`)
9. Write test: card deactivation cascades all categories to INACTIVE
10. Write test: card reactivation does not restore category statuses
11. Refactor for clean code

**Tests:**
- Test: `should default all category statuses to ACTIVE when card is created` (TC-015)
- Test: `should change category status to INACTIVE when deactivateCategory called`
- Test: `should change category status to ACTIVE when activateCategory called`
- Test: `getCategoryStatus` returns current status after mutation
- Test: deactivating a category does not change card-level status
- Test: `should set all category statuses to INACTIVE when card is deactivated` (TC-018)
- Test: `should not restore category statuses when card is reactivated` (TC-019)

**Commits:**
- test(domain): add Card category status tests
- feat(domain): add categoryStatuses field to Card entity
- feat(domain): add activateCategory and deactivateCategory methods
- feat(domain): cascade all categories to INACTIVE on card deactivation
- test(domain): add card deactivation cascade and reactivation tests
- refactor(domain): ensure Card categoryStatuses initialized for all categories

### 1.3 Implement CategoryStatusUpdateRequest DTO
**File:** `src/main/java/com/authorizer/api/dto/CategoryStatusUpdateRequest.java`

**Steps:**
1. Create record `CategoryStatusUpdateRequest(CategoryStatus status)` with `@NotNull` on `status`
2. Write failing test: valid and invalid request deserialization

**Tests:**
- Test: `should deserialize valid request body with ACTIVE status`
- Test: `should deserialize valid request body with INACTIVE status`
- Test: `should fail validation when status is null`

**Commits:**
- test(dto): add CategoryStatusUpdateRequest deserialization tests
- feat(dto): implement CategoryStatusUpdateRequest record

### 1.4 Implement CategoryStatusResponse DTO
**File:** `src/main/java/com/authorizer/api/dto/CategoryStatusResponse.java`

**Steps:**
1. Create record `CategoryStatusResponse(String category, CategoryStatus status)`
2. Add static factory `from(Category category, CategoryStatus status)`

**Tests:**
- Test: `should create response from category and status`

**Commits:**
- feat(dto): implement CategoryStatusResponse record

### 1.5 Extend BalanceResponse DTO with categoryStatus
**File:** `src/main/java/com/authorizer/api/dto/BalanceResponse.java`

> **Breaking change:** `BalanceResponse` is a Java record with 2 existing usages in `CardController` (lines 47–48 and 62–63). Adding `categoryStatus` as 4th component requires updating both call sites. No existing tests reference the constructor directly — zero test breakage risk.

**Steps:**
1. Write failing test: `GET /cards/{cardId}/balance/{category}` response includes `categoryStatus` field
2. Add `CategoryStatus categoryStatus` field to `BalanceResponse` record (4th component)
3. Fix `CardController.addBalance` (line 47): add `card.getCategoryStatus(request.category())` as 4th arg
4. Fix `CardController.getBalance` (line 62): add `card.getCategoryStatus(cat)` as 4th arg
5. Make test pass
6. Verify existing balance query tests still pass

**Tests:**
- Test: `should include categoryStatus ACTIVE in balance response when category is active`
- Test: `should include categoryStatus INACTIVE in balance response when category is inactive`

**Commits:**
- test(dto): add categoryStatus field tests for BalanceResponse
- feat(dto): add categoryStatus to BalanceResponse record
- feat(api): update BalanceResponse constructor calls in CardController with categoryStatus

---

## Phase 2: Authorization Rule — Category Active Check

### 2.1 Extend CategoryBalanceChecker to Enforce Category Status
**File:** `src/main/java/com/authorizer/domain/authorization/CategoryBalanceChecker.java`

**Steps:**
1. Write failing test: transaction denied with `CATEGORY_INACTIVE` when category status is `INACTIVE`
2. Add category status check **before** balance check in `checkBalance` method
3. Return `AuthorizationResult` with `rejectionReason = CATEGORY_INACTIVE` when category is inactive
4. Make test pass
5. Write test: active category proceeds to balance check normally
6. Write test: inactive category bypasses balance entirely (no side effects)
7. Refactor for clean code

**Tests:**
- Test: `should deny with CATEGORY_INACTIVE when category is INACTIVE` (TC-007)
- Test: `should proceed to balance check when category is ACTIVE` (TC-008)
- Test: `should not modify balance when category is inactive`

**Commits:**
- test(domain): add category inactive check tests in CategoryBalanceChecker
- feat(domain): enforce category status check before balance check
- refactor(domain): clean up CategoryBalanceChecker

### 2.2 Extend MEAL Fallback Logic to Skip Inactive Categories
**File:** `src/main/java/com/authorizer/domain/authorization/CategoryBalanceChecker.java`

**Steps:**
1. Write failing test: FOOD skipped in fallback when FOOD is `INACTIVE`, GENERAL used instead (TC-014)
2. Modify MEAL fallback loop to skip categories where `getCategoryStatus(category) == INACTIVE`
3. Make test pass
4. Write test: all fallback categories inactive → deny with `INSUFFICIENT_BALANCE`
5. Write test: FOOD active and GENERAL inactive → normal FOOD fallback applies

**Tests:**
- Test: `should skip inactive FOOD category in MEAL fallback and use GENERAL` (TC-014)
- Test: `should deny with INSUFFICIENT_BALANCE when all fallback categories inactive`
- Test: `should use FOOD fallback normally when FOOD is active and GENERAL inactive`

**Commits:**
- test(domain): add MEAL fallback inactive category skip tests
- feat(domain): skip inactive categories in MEAL fallback chain
- refactor(domain): extract fallback iteration into helper method

---

## Phase 3: REST API — Category Status Endpoint & Card Activation

### 3.1 Extend CardController — Card Activation Support + Cascade
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test: `PUT /cards/{cardId}/status` with `{"status": "ACTIVE"}` returns `200 OK` and activates card (TC-001)
2. Add `card.activate()` method on `Card` domain entity (if not present)
3. Extend `updateStatus` endpoint handler: if `status == ACTIVE`, call `card.activate()`; if `INACTIVE`, call `card.deactivate()` (already cascades categories per Phase 1.2)
4. Wrap entire `updateStatus` method body in `featureFlagExecutor.execute("ft-categories-on-off", onActive, onDisable)`
5. `onDisable` returns `ResponseEntity` with `503` and structured error body
6. Make test pass
7. Write test: deactivation cascades all categories to INACTIVE in response
8. Write test: reactivation returns card ACTIVE but categories remain INACTIVE (TC-019)
9. Write test: flag disabled → `503` on card status endpoint (TC-003)
10. Write test: already ACTIVE card returns `200` without change (TC-016)
11. Refactor for clean code

**Tests:**
- Test: `should activate card when flag is enabled and card is inactive` (TC-001)
- Test: `should set all categories to INACTIVE when card is deactivated` (TC-018)
- Test: `should not restore category statuses when card is reactivated` (TC-019)
- Test: `should return 503 when flag is disabled on card status endpoint` (TC-003)
- Test: `should return 200 when activating already active card` (TC-016)
- Test: `should return 200 when deactivating already inactive card`
- Test: `should return 404 when card not found on card status update`

**Commits:**
- test(api): add card activation and flag gate tests for status endpoint
- feat(domain): add activate method to Card entity
- feat(api): gate card status endpoint with FeatureFlagExecutor
- feat(api): add card activation handling in updateStatus
- test(api): add cascade category status tests on card deactivation
- refactor(api): clean up updateStatus handler

### 3.2 Implement Category Status Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test: `PUT /cards/{cardId}/categories/FOOD/status` with `{"status": "INACTIVE"}` returns `200` (TC-004)
2. Add `@PutMapping("/cards/{cardId}/categories/{category}/status")` handler `updateCategoryStatus`
3. Inject `FeatureFlagExecutor` into `CardController` constructor
4. Wrap handler body in `featureFlagExecutor.execute("ft-categories-on-off", onActive, onDisable)`
5. `onActive`: parse category, validate card exists, validate category on card, call `card.deactivateCategory` or `card.activateCategory`, persist, return `200`
6. `onDisable`: return `503` with structured error body
7. Resolve `IllegalArgumentException` for unknown category enum → `400`
8. Make test pass
9. Write tests for: flag off (TC-006), card not found (TC-009), invalid category (TC-010), category not on card (TC-011), idempotent (TC-013)
10. Refactor for clean code

**Tests:**
- Test: `should deactivate category when flag is enabled` (TC-004)
- Test: `should activate category when flag is enabled and category is inactive` (TC-005)
- Test: `should return 503 when flag is disabled on category status endpoint` (TC-006)
- Test: `should return 404 when card does not exist on category status endpoint` (TC-009)
- Test: `should return 400 when category value is invalid` (TC-010)
- Test: `should return 404 when category is not registered on card` (TC-011)
- Test: `should return 200 without change when category already has requested status` (TC-013)

**Commits:**
- test(api): add category status endpoint tests
- feat(api): implement PUT /cards/{cardId}/categories/{category}/status
- feat(api): inject FeatureFlagExecutor into CardController
- feat(api): handle category not found and invalid category errors
- refactor(api): extract feature flag executor call into helper

### 3.3 Implement FeatureDisabledResponse DTO
**File:** `src/main/java/com/authorizer/api/dto/FeatureDisabledResponse.java`

**Steps:**
1. Create record `FeatureDisabledResponse(String error, String message)`
2. Add static factory `featureDisabled(String flagKey)`

**Tests:**
- Test: `should create response with FEATURE_DISABLED error and flag name in message`

**Commits:**
- feat(dto): implement FeatureDisabledResponse record

---

## Phase 4: AOP Instrumentation

### 4.1 Annotate Endpoints with @WatchFeatureFlag
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test: Micrometer `MeterRegistry` records `feature_flag.watch` metric when `updateCategoryStatus` is invoked (TC-017)
2. Add `@WatchFeatureFlag(flagKeys = ["ft-categories-on-off"], description = "Card status and category management endpoint")` to `updateStatus` method
3. Add `@WatchFeatureFlag(flagKeys = ["ft-categories-on-off"], description = "Category activation/deactivation endpoint")` to `updateCategoryStatus` method
4. Verify AOP proxy is active (Spring context test, not `this.` call)
5. Make test pass

**Tests:**
- Test: `should record WatchFeatureFlag metric when category endpoint is invoked` (TC-017)
- Test: `should record WatchFeatureFlag metric when card status endpoint is invoked`

**Commits:**
- test(aop): add WatchFeatureFlag metric recording tests
- feat(aop): annotate updateStatus with @WatchFeatureFlag
- feat(aop): annotate updateCategoryStatus with @WatchFeatureFlag

### 4.2 Annotate Endpoints with @HiFeatureFlag (Per Method)
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Add `@HiFeatureFlag(flagKeys = {"ft-categories-on-off"}, description = "Card status activation/deactivation endpoint")` on `updateStatus` method
2. Add `@HiFeatureFlag(flagKeys = {"ft-categories-on-off"}, description = "Category activation/deactivation endpoint")` on `updateCategoryStatus` method
3. Write test: application context loads and `HiFeatureFlagStartupListener` logs **two** distinct entries (one per method) without error (Fact 9)
4. Make test pass

**Tests:**
- Test: `should log ft-categories-on-off flag at startup for updateStatus method`
- Test: `should log ft-categories-on-off flag at startup for updateCategoryStatus method`
- Test: `should not throw on startup when flag key is declared in HiFeatureFlag per method`

**Commits:**
- test(aop): add HiFeatureFlag per-method startup inventory test
- feat(aop): annotate updateStatus with @HiFeatureFlag
- feat(aop): annotate updateCategoryStatus with @HiFeatureFlag

---

## Phase 5: Integration Tests

### 5.1 Integration Test — Card Activation/Deactivation with Flag
**File:** `src/test/java/com/authorizer/integration/CardStatusFeatureFlagIntegrationTest.java`

**Steps:**
1. Use `@SpringBootTest` with `FakeFeatureFlagClient` override (no SDK key required)
2. Write test: flag ON + activate card → `200`, card is `ACTIVE`
3. Write test: flag ON + deactivate card → `200`, card is `INACTIVE`, **all categories are `INACTIVE`**
4. Write test: flag ON + reactivate card → `200`, card is `ACTIVE`, categories **remain `INACTIVE`**
5. Write test: flag OFF → `503` on both cases
6. Write test: idempotent activation/deactivation

**Tests:**
- Test: `should return 200 and activate card when flag is enabled` (TC-001)
- Test: `should return 200 and deactivate card when flag is enabled` (TC-002)
- Test: `should set all categories to INACTIVE when card is deactivated` (TC-018)
- Test: `should not restore category statuses when card is reactivated` (TC-019)
- Test: `should return 503 when flag is disabled on PUT /cards/{cardId}/status` (TC-003)
- Test: `should return 200 idempotently when card already has requested status` (TC-012)

**Commits:**
- test(integration): add card status feature flag integration tests
- test(integration): add cascade and reactivation integration tests

### 5.0 Smoke Test — ConfigCat Real SDK (Manual, Excluded from CI)
**File:** `src/test/java/com/authorizer/integration/ConfigCatSmokeTest.java`

> Run manually only: `mvn test -Dgroups=configcat-smoke -DCONFIGCAT_SDK_KEY=<key>`. Never runs in CI.

**Steps:**
1. Create `ConfigCatSmokeTest` annotated with `@Tag("configcat-smoke")` and `@SpringBootTest`
2. Do **not** use `FakeFeatureFlagClient` — let real `ConfigCatFeatureFlagClient` be loaded
3. Assert only that `FeatureFlagExecutor.execute` returns a non-null value without throwing
4. Add Surefire exclusion in `pom.xml` to exclude `configcat-smoke` tag from default `mvn test` run

**Tests:**
- Test: `should evaluate flag without throwing when real ConfigCat SDK key is provided`

**Commits:**
- test(smoke): add ConfigCat SDK smoke test excluded from CI
- feat(config): exclude configcat-smoke tag from default Surefire execution

### 5.2 Integration Test — Category Status with Flag
**File:** `src/test/java/com/authorizer/integration/CategoryStatusFeatureFlagIntegrationTest.java`

**Steps:**
1. Use `@SpringBootTest` with `FakeFeatureFlagClient` override
2. Write test: flag ON + deactivate category → `200`, category is `INACTIVE`
3. Write test: flag ON + activate category → `200`, category is `ACTIVE`
4. Write test: flag OFF → `503`
5. Write test: card not found → `404`
6. Write test: invalid category → `400`
7. Write test: category not on card → `404`
8. Write test: idempotent

**Tests:**
- Test: `should return 200 and deactivate category when flag enabled` (TC-004)
- Test: `should return 200 and activate category when flag enabled` (TC-005)
- Test: `should return 503 when flag is disabled` (TC-006)
- Test: `should return 404 when card not found` (TC-009)
- Test: `should return 400 when category is invalid` (TC-010)
- Test: `should return 404 when category not on card` (TC-011)
- Test: `should return 200 idempotently` (TC-013)

**Commits:**
- test(integration): add category status feature flag integration tests

### 5.3 Integration Test — Transaction Denied for Inactive Category
**File:** `src/test/java/com/authorizer/integration/CategoryInactiveTransactionIntegrationTest.java`

**Steps:**
1. Use `@SpringBootTest` with `FakeFeatureFlagClient`
2. Register card, add balance, deactivate category via endpoint
3. Submit transaction → assert denied with `CATEGORY_INACTIVE` (TC-007)
4. Activate category, submit transaction → assert authorized (TC-008)
5. Test MEAL fallback skipping inactive FOOD → authorized from GENERAL (TC-014)

**Tests:**
- Test: `should deny transaction with CATEGORY_INACTIVE when category is inactive` (TC-007)
- Test: `should authorize transaction normally when category is active` (TC-008)
- Test: `should skip inactive FOOD and use GENERAL in MEAL fallback` (TC-014)

**Commits:**
- test(integration): add inactive category transaction denial integration tests
- test(integration): add MEAL fallback inactive category integration test

---

## Implementation Notes

### Branch Strategy
- Each phase is implemented in a separate feature branch
- Branch naming convention: `feature/{description}`
- After phase completion, use @workflow:pepare-pr to create PR and merge to main
- Do not reuse feature branches after merge (per global rules)
- Start each subsequent phase from updated main branch

### Commit Strategy
- Follow TDD: write failing test first, then implementation using @skills:tdd-expert
- Make granular commits for each sub-task using @workflow:pre-commit
- Use conventional commit format as in @workflow:commit-message-convention
- Each commit must be independently testable

### Testing Strategy
- Write failing test before implementation (TDD) @skills:tdd-expert
- Unit tests for domain logic (`CategoryStatus`, `Card` mutations, `CategoryBalanceChecker`)
- Controller-layer tests with `MockMvc` and `FakeFeatureFlagClient`
- Integration tests with `@SpringBootTest` for end-to-end scenarios
- `FakeFeatureFlagClient` used in all tests — no real ConfigCat calls in CI
- All tests must pass before commit; linting (Checkstyle) must pass
- Before commit, invoke @workflow:pre-commit

### Code Quality Standards
- Maintain Hexagonal Architecture pattern (domain has zero dependency on `feature-gate-middleware`)
- `FeatureFlagExecutor` is injected into controllers (infrastructure/API layer only)
- Domain layer (`Card`, `CategoryBalanceChecker`) has no knowledge of feature flags
- Feature flag gate is a cross-cutting concern applied at the API layer only
- Follow Java best practices (clean code, SOLID principles)
- Always follow @rules:cascade-response-spec

### Dependencies Between Phases
- Phase 0: No dependencies (prerequisite)
- Phase 1: Depends on Phase 0
- Phase 2: Depends on Phase 1
- Phase 3: Depends on Phase 1, Phase 2
- Phase 4: Depends on Phase 3
- Phase 5: Depends on Phase 4

### Risk Mitigation
- `FakeFeatureFlagClient` isolates tests from ConfigCat availability
- Feature flag check is at the API boundary — domain logic is unaware and unchanged for non-gated flows
- Idempotent endpoints prevent double-mutation issues
- Phase 0 validates library integration before any feature code is written
- Fallback to `onDisable` in `FeatureFlagExecutor` is fail-safe — any SDK error defaults to disabled

### Success Criteria Check
- [ ] All open questions in specification.md are resolved (done)
- [ ] `feature-gate-middleware` resolves from GitHub Packages in CI
- [ ] `FakeFeatureFlagClient` works offline — no `CONFIGCAT_SDK_KEY` required in tests
- [ ] `CategoryStatus` enum implemented and all existing tests still pass
- [ ] Card activation (was deactivate-only) works and is gated by feature flag
- [ ] Card deactivation cascades all category statuses to `INACTIVE` (TC-018)
- [ ] Card reactivation does **not** restore category statuses (TC-019)
- [ ] `GET /cards/{cardId}/balance/{category}` response includes `categoryStatus` field
- [ ] `PUT /cards/{cardId}/categories/{category}/status` endpoint is functional
- [ ] Transactions against inactive categories are denied with `CATEGORY_INACTIVE`
- [ ] MEAL fallback correctly skips inactive fallback categories
- [ ] `503` returned on both endpoints when flag is off
- [ ] `@WatchFeatureFlag` metrics recorded in Micrometer
- [ ] `@HiFeatureFlag` logs flag at startup **per method** (two entries)
- [ ] All unit tests pass
- [ ] All integration tests pass
- [ ] No regressions in existing test suite (phases 1–6 from main plan)

---

## Authorization Required

All open questions are resolved. This implementation plan is **ready for review**. Please authorize before beginning implementation of Phase 0.
