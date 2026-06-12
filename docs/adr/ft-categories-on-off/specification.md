# Categories On/Off Feature — Specification

## Overview

This feature introduces two capabilities gated by feature flags using the `feature-gate-middleware` library:

1. **Card Activation/Deactivation** — Extends the existing `PUT /cards/{cardId}/status` endpoint to support both activation (`ACTIVE`) and deactivation (`INACTIVE`), replacing the current deactivate-only implementation.
2. **Category Activation/Deactivation** — New endpoint `PUT /cards/{cardId}/categories/{category}/status` that enables or disables individual benefit categories on a card, blocking all transactions for disabled categories.

Both capabilities are controlled by the feature flag `ft-categories-on-off`. When the flag is **disabled**, the endpoints respond with `HTTP 503 Service Unavailable`. When **enabled**, the full behavior described below applies.

## Status

Planning

> Planning: all open questions resolved. Implementation authorized after plan review.

## Scope

### Included

- Feature flag gate on `PUT /cards/{cardId}/status` (activation + deactivation)
- New endpoint `PUT /cards/{cardId}/categories/{category}/status`
- `CategoryStatus` enum: `ACTIVE` | `INACTIVE`
- Domain rule: transactions against `INACTIVE` category are denied with `CATEGORY_INACTIVE` error
- Feature flag fallback: `HTTP 503` with structured error body when flag is off
- `@WatchFeatureFlag` AOP instrumentation on both endpoints (Micrometer metrics)
- `@HiFeatureFlag` startup inventory declaration
- Integration of `feature-gate-middleware` library via Maven (GitHub Packages)

### NOT in Scope

- Changing category assignment for a card (category is static post-registration)
- Batch activation/deactivation of all categories at once
- Automatic re-activation of categories by time-based rules
- Per-user or per-card targeting for the feature flag (global on/off only)
- ConfigCat dashboard configuration (assumed pre-existing or environment-provided)
- Card balance modification when a category is deactivated

## Integration: feature-gate-middleware

**Library**: `io.featuregate:feature-gate-middleware:0.1.0-SNAPSHOT` (GitHub Packages)
**Artifacts used**:

| Artifact | Usage |
|---|---|
| `FeatureFlagExecutor.execute(flag, onActive, onDisable)` | Gates endpoint execution; returns `503` via `onDisable` |
| `@WatchFeatureFlag(flagKeys = ["ft-categories-on-off"])` | AOP instrumentation — records Micrometer metrics per invocation |
| `@HiFeatureFlag(flagKeys = ["ft-categories-on-off"])` | Declares flag inventory at startup for living documentation |
| `FeatureFlagContext` | Not required — global flag, no per-user targeting |

**Configuration required in `application.yml`**:

```yaml
feature-gate:
  configcat:
    sdk-key: ${CONFIGCAT_SDK_KEY}
  watch:
    enabled: true
  hi:
    enabled: true
```

**Flag key**: `ft-categories-on-off`

## Facts

### Fact 1: Card Activation via Feature Flag (New)

Given the feature flag `ft-categories-on-off` is **enabled**
And an `INACTIVE` card exists
When `PUT /cards/{cardId}/status` is requested with body `{"status": "ACTIVE"}`
Then card status changes to `ACTIVE`
And response `200 OK` with updated card data is returned
And Micrometer metric `feature_flag.watch` is recorded for `ft-categories-on-off`

### Fact 2: Card Deactivation via Feature Flag (Existing, now gated)

Given the feature flag `ft-categories-on-off` is **enabled**
And an `ACTIVE` card exists
When `PUT /cards/{cardId}/status` is requested with body `{"status": "INACTIVE"}`
Then card status changes to `INACTIVE`
And response `200 OK` with updated card data is returned
And Micrometer metric `feature_flag.watch` is recorded for `ft-categories-on-off`

### Fact 3: Card Status Endpoint Blocked When Flag Off

Given the feature flag `ft-categories-on-off` is **disabled**
When `PUT /cards/{cardId}/status` is requested with any body
Then response `503 Service Unavailable` is returned
And body contains `{"error": "FEATURE_DISABLED", "message": "Feature ft-categories-on-off is currently disabled"}`
And card status is **unchanged**
And no Micrometer metric is recorded for this invocation

### Fact 4: Category Deactivation

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists with category `FOOD` in status `ACTIVE`
When `PUT /cards/{cardId}/categories/FOOD/status` is requested with body `{"status": "INACTIVE"}`
Then category `FOOD` status changes to `INACTIVE` on the card
And response `200 OK` with updated category data is returned
And Micrometer metric `feature_flag.watch` is recorded for `ft-categories-on-off`

### Fact 5: Category Activation

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists with category `FOOD` in status `INACTIVE`
When `PUT /cards/{cardId}/categories/FOOD/status` is requested with body `{"status": "ACTIVE"}`
Then category `FOOD` status changes to `ACTIVE` on the card
And response `200 OK` with updated category data is returned

### Fact 6: Category Endpoint Blocked When Flag Off

Given the feature flag `ft-categories-on-off` is **disabled**
When `PUT /cards/{cardId}/categories/{category}/status` is requested with any body
Then response `503 Service Unavailable` is returned
And body contains `{"error": "FEATURE_DISABLED", "message": "Feature ft-categories-on-off is currently disabled"}`
And category status is **unchanged**

### Fact 7: Transaction Denied for Inactive Category

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists with category `FOOD` in status `INACTIVE`
When a transaction is requested for a merchant in category `FOOD`
Then the transaction is denied
And rejection reason is `CATEGORY_INACTIVE`
And transaction is recorded with status `DENIED` and reason `CATEGORY_INACTIVE`
And card balance is **unchanged**

### Fact 8: Transaction Allowed for Active Category

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists with category `FOOD` in status `ACTIVE` and sufficient balance
When a transaction is requested for a merchant in category `FOOD`
Then the transaction is authorized normally (existing behavior preserved)

### Fact 9: Startup Flag Inventory

Given the application starts
When Spring context finishes loading
Then the flag `ft-categories-on-off` is logged at startup via `@HiFeatureFlag` **per method**
And each annotated method produces its own log entry describing the specific endpoint and flag

### Fact 10: Non-Existent Card Returns 404

Given the feature flag `ft-categories-on-off` is **enabled**
And no card exists with the given `cardId`
When `PUT /cards/{cardId}/categories/{category}/status` is requested
Then response `404 Not Found` is returned
And body contains `{"error": "CARD_NOT_FOUND"}`

### Fact 11: Invalid Category Returns 400

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists with the given `cardId`
When `PUT /cards/{cardId}/categories/INVALID/status` is requested
Then response `400 Bad Request` is returned
And body contains `{"error": "INVALID_CATEGORY"}`

### Fact 12: Category Not Present on Card Returns 404

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists without a registered balance entry for `TRANSPORTATION`
When `PUT /cards/{cardId}/categories/TRANSPORTATION/status` is requested
Then response `404 Not Found` is returned
And body contains `{"error": "CATEGORY_NOT_FOUND_ON_CARD"}`

### Fact 13: MEAL Fallback Respects Category Status

Given the feature flag `ft-categories-on-off` is **enabled**
And a card has `MEAL` with insufficient balance
And `FOOD` category is `INACTIVE`
And `GENERAL` category is `ACTIVE` with sufficient balance
When a transaction for a `MEAL` merchant is requested
Then `FOOD` fallback is **skipped** (FOOD is inactive)
And transaction is authorized from `GENERAL`

### Fact 14: Card Deactivation Cascades Category Statuses

Given the feature flag `ft-categories-on-off` is **enabled**
And a card exists with categories `FOOD` (`ACTIVE`), `MEAL` (`ACTIVE`), `GENERAL` (`ACTIVE`)
When `PUT /cards/{cardId}/status` is requested with body `{"status": "INACTIVE"}`
Then card status changes to `INACTIVE`
And **all** category statuses on the card change to `INACTIVE`
And response `200 OK` is returned

### Fact 15: Card Reactivation Does Not Restore Category Statuses

Given a previously deactivated card (all categories `INACTIVE`)
When `PUT /cards/{cardId}/status` is requested with body `{"status": "ACTIVE"}`
Then card status changes to `ACTIVE`
And all category statuses **remain `INACTIVE`**
And the user must activate each category individually via `PUT /cards/{cardId}/categories/{category}/status`

## Testing Strategy Without External Environment

As there is no ConfigCat environment available, all tests use a `FakeFeatureFlagClient` — a local implementation of the `FeatureFlagClient` interface from `feature-gate-middleware` backed by a `Map<String, Boolean>`. This is the same pattern used by the library's own test suite.

```java
public class FakeFeatureFlagClient implements FeatureFlagClient {
    private final Map<String, Boolean> flags = new HashMap<>();

    public void setFlag(String key, boolean value) { flags.put(key, value); }

    @Override
    public boolean isActive(String flagKey, FeatureFlagContext context) {
        return flags.getOrDefault(flagKey, false);
    }
}
```

Registered as a `@TestConfiguration` `@Primary` bean, it overrides `ConfigCatFeatureFlagClient` in all test contexts. No network calls, no SDK key, no external account required.

### Validating the Real ConfigCat Integration

When a `CONFIGCAT_SDK_KEY` is eventually available, a single **smoke test** tagged `@Tag("configcat-smoke")` validates SDK connectivity without testing business logic:

```java
@Tag("configcat-smoke")
@SpringBootTest
class ConfigCatSmokeTest {
    @Autowired FeatureFlagExecutor executor;

    @Test
    void shouldEvaluateFlagWithoutThrowing() {
        Boolean result = executor.execute(
            "ft-categories-on-off",
            () -> true,
            () -> false
        );
        assertThat(result).isNotNull();
    }
}
```

This test is **excluded from CI** by default. It is run manually: `mvn test -Dgroups=configcat-smoke -DCONFIGCAT_SDK_KEY=<key>`. It asserts only that the SDK connected and returned a value — business rules are covered by `FakeFeatureFlagClient` tests.

### GitHub Packages Authentication

`feature-gate-middleware` is published to GitHub Packages (not Maven Central). Authentication is required even for read access. Two changes are needed:

1. **`pom.xml`** — add the repository pointing to `https://maven.pkg.github.com/soraiayugulis/feature-gate-middleware`
2. **`~/.m2/settings.xml`** (local) — add server entry with `${env.GITHUB_TOKEN}`
3. **`.github/workflows/pr-validation.yml`** — add `GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}` env to the test step (built-in secret, no manual configuration needed)

---

## Rules

### Rule 1: Feature Flag Gate
Input: HTTP request to gated endpoints
Pre-condition: `FeatureFlagExecutor` evaluates `ft-categories-on-off`
Output:
- If flag is `true` (enabled): request proceeds to handler
- If flag is `false` (disabled): HTTP 503 returned immediately with structured error body
Post-condition: No state mutation occurs when flag is off

### Rule 2: Card Status Update (Extended)
Input: `PUT /cards/{cardId}/status` with `{"status": "ACTIVE" | "INACTIVE"}`
Pre-condition: card exists, flag is enabled
Output:
- If `status == ACTIVE` and card is `INACTIVE`: card becomes `ACTIVE`; category statuses remain as-is (all `INACTIVE` — user must reactivate individually)
- If `status == INACTIVE` and card is `ACTIVE`: card becomes `INACTIVE`; **all category statuses are set to `INACTIVE`**
- If card is already in requested status: `200 OK` returned, no change (idempotent)
- If card not found: `404 Not Found`
- If status value invalid: `400 Bad Request`
Post-condition: card persisted with updated status and cascaded category statuses if deactivated

### Rule 3: Category Status Update
Input: `PUT /cards/{cardId}/categories/{category}/status` with `{"status": "ACTIVE" | "INACTIVE"}`
Pre-condition: card exists, category is valid enum value, category is registered on card, flag is enabled
Output:
- If `status == ACTIVE`: category status becomes `ACTIVE`
- If `status == INACTIVE`: category status becomes `INACTIVE`
- If already in requested status: `200 OK` returned, no change (idempotent)
- If card not found: `404 Not Found`
- If category value invalid: `400 Bad Request`
- If category not registered on card: `404 Not Found`
Post-condition: card persisted with updated category status

### Rule 4: Category Active Check During Authorization
Input: card, requested category (after merchant-to-category mapping)
Pre-condition: card is `ACTIVE`, category is resolved
Output:
- If category `status == INACTIVE`: authorization denied with `CATEGORY_INACTIVE`
- If category `status == ACTIVE`: proceed with existing balance check
Post-condition: no balance change when category is inactive

### Rule 5: Fallback Chain Skips Inactive Categories
Input: MEAL transaction with insufficient MEAL balance
Pre-condition: flag is enabled, MEAL fallback chain is `[FOOD, GENERAL]`
Output:
- For each category in fallback chain: skip if `status == INACTIVE`
- Only check balance if category `status == ACTIVE`
- If all active fallback categories are exhausted: deny with `INSUFFICIENT_BALANCE`

### Rule 6: CategoryStatus Default
Input: card creation (existing `POST /cards` endpoint)
Pre-condition: card is being registered
Output: all category statuses default to `ACTIVE`
Post-condition: no behavioral change for existing card registration

### Rule 7: Metrics Recording
Input: request to `PUT /cards/{cardId}/status` or `PUT /cards/{cardId}/categories/{category}/status`
Pre-condition: `@WatchFeatureFlag` AOP aspect is active
Output: Micrometer counter `feature_flag.watch` incremented with tags `flag=ft-categories-on-off`, `result=active|inactive`
Post-condition: metric recorded regardless of business logic outcome (success or 4xx)

## Test Cases

### TC-001: Card Activation — Flag Enabled
Maps to: Fact 1, Rule 2
Test: `should activate card when flag is enabled and card is inactive`

### TC-002: Card Deactivation — Flag Enabled
Maps to: Fact 2, Rule 2
Test: `should deactivate card when flag is enabled and card is active`

### TC-003: Card Status — Flag Off Returns 503
Maps to: Fact 3, Rule 1
Test: `should return 503 when flag is disabled on card status endpoint`

### TC-004: Category Deactivation — Flag Enabled
Maps to: Fact 4, Rule 3
Test: `should deactivate category when flag is enabled`

### TC-005: Category Activation — Flag Enabled
Maps to: Fact 5, Rule 3
Test: `should activate category when flag is enabled and category is inactive`

### TC-006: Category Status — Flag Off Returns 503
Maps to: Fact 6, Rule 1
Test: `should return 503 when flag is disabled on category status endpoint`

### TC-007: Transaction Denied for Inactive Category
Maps to: Fact 7, Rule 4
Test: `should deny transaction with CATEGORY_INACTIVE when category is inactive`

### TC-008: Transaction Allowed for Active Category
Maps to: Fact 8
Test: `should authorize transaction normally when category is active`

### TC-009: Card Not Found — Category Endpoint
Maps to: Fact 10
Test: `should return 404 when card does not exist on category status endpoint`

### TC-010: Invalid Category Returns 400
Maps to: Fact 11
Test: `should return 400 when category value is invalid`

### TC-011: Category Not on Card Returns 404
Maps to: Fact 12
Test: `should return 404 when category is not registered on card`

### TC-012: Idempotent Card Status Update
Maps to: Rule 2
Test: `should return 200 without change when card already has requested status`

### TC-013: Idempotent Category Status Update
Maps to: Rule 3
Test: `should return 200 without change when category already has requested status`

### TC-014: MEAL Fallback Skips Inactive Category
Maps to: Fact 13, Rule 5
Test: `should skip inactive FOOD category in MEAL fallback and use GENERAL`

### TC-015: CategoryStatus Defaults to ACTIVE on Card Creation
Maps to: Rule 6
Test: `should default all category statuses to ACTIVE when card is created`

### TC-016: Card Status Update Idempotent — Already ACTIVE
Maps to: Rule 2
Test: `should return 200 when activating already active card`

### TC-017: Micrometer Metric Recorded on Category Endpoint
Maps to: Fact 1, Rule 7
Test: `should record WatchFeatureFlag metric when category endpoint is invoked`

### TC-018: Card Deactivation Cascades All Categories
Maps to: Fact 14, Rule 2
Test: `should set all category statuses to INACTIVE when card is deactivated`

### TC-019: Card Reactivation Does Not Restore Categories
Maps to: Fact 15, Rule 2
Test: `should not restore category statuses when card is reactivated`

## Edge Cases

- Card status update with the same status as current (idempotent — no error, no mutation)
- Category status update with same status as current (idempotent)
- MEAL fallback with all fallback categories inactive → deny with `INSUFFICIENT_BALANCE`
- MEAL fallback with FOOD inactive but GENERAL active and exact balance
- Transaction for GENERAL category when GENERAL itself is inactive
- Card with no categories registered (edge case post-creation if categories are lazily added)
- Feature flag evaluated during high concurrency (no race conditions on flag evaluation — evaluated per request, stateless)
- Category endpoint called with lowercase category string (e.g., `food`) → must normalize or return `400`

## Error Conditions

| Error Code | HTTP Status | Trigger |
|---|---|---|
| `FEATURE_DISABLED` | 503 | Flag `ft-categories-on-off` is off |
| `CARD_NOT_FOUND` | 404 | `cardId` does not exist in repository |
| `INVALID_CATEGORY` | 400 | Category path variable is not a valid `Category` enum value |
| `CATEGORY_NOT_FOUND_ON_CARD` | 404 | Card exists but does not have the requested category registered |
| `INVALID_STATUS` | 400 | Status body value is not `ACTIVE` or `INACTIVE` |
| `CATEGORY_INACTIVE` | 200 (denied transaction) | Transaction attempted on inactive category |

## Constraints

### Technical Constraints
- Library `feature-gate-middleware` is Kotlin-based; Java project must call it from Java (uses standard JVM interop)
- `@WatchFeatureFlag` is Spring AOP — requires proxy-based invocation (no `this.` internal calls)
- Flag evaluation is CPU-bound, O(1) — no I/O in critical path
- `FeatureFlagExecutor.execute` must not be called inside a constructor or `@PostConstruct` method
- `CONFIGCAT_SDK_KEY` must be provided as environment variable; never hardcoded

### Business Constraints
- A card with `INACTIVE` categories is still `ACTIVE` at the card level
- Deactivating a category does not forfeit or zero the category balance
- Category status is per-card, not global
- Only categories registered on the card (i.e., with a balance entry) can have their status managed

## Open Questions

> All questions resolved. Specification approved for implementation planning.

1. Should the `GET /cards/{cardId}` response include the `categoryStatus` map? **NO**
2. Should the `GET /cards/{cardId}/balance/{category}` response include `categoryStatus`? **YES** — include `categoryStatus` field in `BalanceResponse`
3. Is ConfigCat SDK key available in the current environment? **NO** — use `FakeFeatureFlagClient` for all tests (see Testing Strategy section above). No external account or SDK key required.
4. Should the feature flag use per-card targeting? **NO — global flag only** (no `FeatureFlagContext` needed)
5. Should `@HiFeatureFlag` be per-method or per-class? **Per method** — each endpoint method is annotated independently
6. When a card is deactivated, should categories be preserved or cascaded? **Cascade**: deactivating a card sets all categories to `INACTIVE`. Reactivating the card does **not** restore categories — user reactivates each category individually.
