# Credit Card Authorizer API - Step-by-Step Implementation Plan

## Status: In Planning
## Commit Authorization: Not Authorized
## Specification: docs/specification.md
## Agent Instructions: use @workflow:new-feature-sdd and @rules:cascade-response-spec

This document provides a detailed, phased implementation plan for the Credit Card Sales Authorizer API based on the specification in docs/specification.md. The system implements a multi-service benefit card authorizer with category-based transaction authorization, including MEAL → FOOD → GENERAL fallback logic.

## Implementation Phases Overview

### Phase 0: Project Setup and Infrastructure (Prerequisite/High Priority)
**Objective:** Set up Java project structure, dependencies, and base infrastructure.

**Dependencies:** None
**Branch:** `feature/project-setup`

### Phase 1: Domain Models Implementation (High Priority)
**Objective:** Implement core domain entities (Card, Transaction, Merchant, Category, Balance).

**Dependencies:** Phase 0
**Branch:** `feature/domain-models`

### Phase 2: Authorization Service Core Logic (High Priority)
**Objective:** Implement transaction authorization with category fallback logic.

**Dependencies:** Phase 1
**Branch:** `feature/authorization-service`

### Phase 3: Repository Layer (High Priority)
**Objective:** Implement data persistence layer with in-memory storage.

**Dependencies:** Phase 1
**Branch:** `feature/repository-layer`

### Phase 4: REST API Endpoints (High Priority)
**Objective:** Implement REST API controllers for all endpoints.

**Dependencies:** Phase 2, Phase 3
**Branch:** `feature/rest-api`

### Phase 5: Fraud Detection Module (Medium Priority)
**Objective:** Implement decoupled fraud detection rules.

**Dependencies:** Phase 2
**Branch:** `feature/fraud-detection`

### Phase 6: Integration and End-to-End Tests (High Priority)
**Objective:** Implement comprehensive integration tests.

**Dependencies:** Phase 4
**Branch:** `feature/integration-tests`

---

## Phase 0: Project Setup and Infrastructure

### 0.1 Initialize Java Project Structure
**File:** `pom.xml` (root)

**Steps:**
1. Create Maven pom.xml with Spring Boot dependencies
2. Add JUnit 5, AssertJ, and Mockito dependencies
3. Configure Java 17 or higher
4. Add build plugins (maven-compiler-plugin, maven-surefire-plugin)
5. Create main application class
6. Verify project builds successfully

**Commits:**
- feat: initialize Maven project with Spring Boot
- feat: add testing dependencies (JUnit 5, AssertJ, Mockito)
- feat: create main application class

### 0.2 Configure Application Properties
**File:** `src/main/resources/application.yml`

**Steps:**
1. Create application.yml with base configuration
2. Configure server port (8080)
3. Configure logging levels

**Commits:**
- feat: configure application properties

### 0.3 Create Package Structure
**File:** `src/main/java/com/authorizer/` (multiple files)

**Steps:**
1. Create domain package
2. Create application package
3. Create infrastructure package
4. Create api package

**Commits:**
- feat: create package structure following hexagonal architecture

---

## Phase 1: Domain Models Implementation

### 1.1 Implement Category Enum
**File:** `src/main/java/com/authorizer/domain/Category.java`

**Steps:**
1. Write failing test for Category enum values
2. Create Category enum with values: FOOD, MEAL, TRANSPORTATION, CULTURE, PHARMACY, GENERAL
3. Add fallback chain logic for MEAL category
4. Make test pass
5. Write tests for fallback chain
6. Refactor for clean code

**Tests:**
- Test: Category enum contains all required values
- Test: MEAL category returns FOOD as first fallback
- Test: MEAL category returns GENERAL as second fallback
- Test: Other categories return empty fallback chain

**Commits:**
- test: add Category enum validation tests
- feat: implement Category enum
- feat: add fallback chain logic for MEAL category
- refactor: clean up Category enum code

### 1.2 Implement Balance Value Object
**File:** `src/main/java/com/authorizer/domain/Balance.java`

**Steps:**
1. Write failing test for Balance creation
2. Create Balance class with amount (BigDecimal) and lastUpdated (LocalDateTime)
3. Add validation for negative amounts
4. Make test pass
5. Write tests for balance operations
6. Refactor for immutability

**Tests:**
- Test: Balance is created with valid amount
- Test: Balance rejects negative amounts
- Test: Balance tracks last updated timestamp
- Test: Balance is immutable

**Commits:**
- test: add Balance creation tests
- feat: implement Balance value object
- feat: add balance validation
- refactor: ensure Balance immutability

### 1.3 Implement Card Entity
**File:** `src/main/java/com/authorizer/domain/Card.java`

**Steps:**
1. Write failing test for Card creation
2. Create Card class with id, number, holderName, status, categories (Map<Category, Balance>)
3. Add card number validation (16 digits, numeric only)
4. Add status enum (ACTIVE, INACTIVE)
5. Make test pass
6. Write tests for card operations
7. Write tests for card validation
8. Refactor for clean code

**Tests:**
- Test: Card is created with valid data
- Test: Card rejects invalid card number format
- Test: Card rejects card number with non-numeric characters
- Test: Card initializes with zero balance for all categories
- Test: Card status can be changed
- Test: Card balance can be updated per category

**Commits:**
- test: add Card creation tests
- feat: implement Card entity
- feat: add card number validation
- feat: add CardStatus enum
- test: add card validation tests
- refactor: clean up Card entity code

### 1.4 Implement Merchant Entity
**File:** `src/main/java/com/authorizer/domain/Merchant.java`

**Steps:**
1. Write failing test for Merchant creation
2. Create Merchant class with id, name, category, status
3. Add validation for merchant name
4. Make test pass
5. Write tests for merchant operations
6. Refactor for clean code

**Tests:**
- Test: Merchant is created with valid data
- Test: Merchant rejects empty name
- Test: Merchant is assigned to exactly one category
- Test: Merchant status can be changed

**Commits:**
- test: add Merchant creation tests
- feat: implement Merchant entity
- feat: add merchant name validation
- refactor: clean up Merchant entity code

### 1.5 Implement Transaction Entity
**File:** `src/main/java/com/authorizer/domain/Transaction.java`

**Steps:**
1. Write failing test for Transaction creation
2. Create Transaction class with id, cardId, merchantId, amount, category, sourceCategory, status, authorizationCode, rejectionReason, createdAt
3. Add status enum (APPROVED, DENIED)
4. Make test pass
5. Write tests for transaction operations
6. Refactor for clean code

**Tests:**
- Test: Transaction is created with valid data
- Test: Transaction tracks both requested and source category
- Test: Transaction with APPROVED status has authorization code
- Test: Transaction with DENIED status has rejection reason
- Test: Transaction timestamp is set automatically

**Commits:**
- test: add Transaction creation tests
- feat: implement Transaction entity
- feat: add TransactionStatus enum
- refactor: clean up Transaction entity code

### 1.6 Implement Authorization Result Value Object
**File:** `src/main/java/com/authorizer/domain/AuthorizationResult.java`

**Steps:**
1. Write failing test for AuthorizationResult creation
2. Create AuthorizationResult class with approved (boolean), authorizationCode (String), rejectionReason (String), sourceCategory (Category)
3. Make test pass
4. Write tests for authorization result scenarios
5. Refactor for clean code

**Tests:**
- Test: AuthorizationResult for approved transaction
- Test: AuthorizationResult for denied transaction
- Test: AuthorizationResult includes source category
- Test: AuthorizationResult is immutable

**Commits:**
- test: add AuthorizationResult tests
- feat: implement AuthorizationResult value object
- refactor: ensure AuthorizationResult immutability

---

## Phase 2: Authorization Service Core Logic

### 2.1 Implement Card Number Validator
**File:** `src/main/java/com/authorizer/domain/validation/CardNumberValidator.java`

**Steps:**
1. Write failing test for card number validation
2. Create CardNumberValidator with validate method
3. Implement validation logic (16 digits, numeric only)
4. Make test pass
5. Write tests for edge cases
6. Refactor for clean code

**Tests:**
- Test: Valid 16-digit card number passes validation
- Test: Card number with less than 16 digits fails
- Test: Card number with more than 16 digits fails
- Test: Card number with non-numeric characters fails
- Test: Empty card number fails
- Test: Null card number fails

**Commits:**
- test: add card number validation tests
- feat: implement CardNumberValidator
- test: add edge case tests
- refactor: clean up validator code

### 2.2 Implement Transaction Amount Validator
**File:** `src/main/java/com/authorizer/domain/validation/TransactionAmountValidator.java`

**Steps:**
1. Write failing test for amount validation
2. Create TransactionAmountValidator with validate method
3. Implement validation logic (0.01 <= amount <= 10000)
4. Make test pass
5. Write tests for edge cases
6. Refactor for clean code

**Tests:**
- Test: Valid amount passes validation
- Test: Amount <= 0 fails with INVALID_AMOUNT
- Test: Amount > 10000 fails with AMOUNT_EXCEEDED
- Test: Amount exactly 0.01 passes
- Test: Amount exactly 10000 passes

**Commits:**
- test: add transaction amount validation tests
- feat: implement TransactionAmountValidator
- test: add edge case tests
- refactor: clean up validator code

### 2.3 Implement Category Balance Checker with Fallback
**File:** `src/main/java/com/authorizer/domain/authorization/CategoryBalanceChecker.java`

**Steps:**
1. Write failing test for balance check with sufficient balance
2. Create CategoryBalanceChecker with checkBalance method
3. Implement balance check logic
4. Implement MEAL → FOOD → GENERAL fallback logic
5. Make test pass
6. Write tests for fallback scenarios
7. Write tests for insufficient balance scenarios
8. Refactor for clean code

**Tests:**
- Test: Sufficient balance in requested category authorizes from that category
- Test: Insufficient MEAL balance checks FOOD and authorizes from FOOD
- Test: Insufficient MEAL and FOOD balance checks GENERAL and authorizes from GENERAL
- Test: Insufficient MEAL, FOOD, and GENERAL balance denies transaction
- Test: Non-MEAL category with insufficient balance denies transaction
- Test: Exact balance match authorizes transaction
- Test: Zero balance denies transaction

**Commits:**
- test: add balance check tests
- feat: implement CategoryBalanceChecker
- feat: implement MEAL fallback logic
- test: add fallback scenario tests
- test: add insufficient balance tests
- refactor: clean up balance checker code

### 2.4 Implement Daily Transaction Limit Checker
**File:** `src/main/java/com/authorizer/domain/authorization/DailyTransactionLimitChecker.java`

**Steps:**
1. Write failing test for daily limit check
2. Create DailyTransactionLimitChecker with checkDailyLimit method
3. Implement daily limit logic (2000 per card, resets at midnight)
4. Make test pass
5. Write tests for limit scenarios
6. Write tests for midnight reset
7. Refactor for clean code

**Tests:**
- Test: Transactions within daily limit are allowed
- Test: Transaction exceeding daily limit is denied
- Test: Transaction exactly at daily limit (2000) is allowed
- Test: Daily total resets at midnight
- Test: Multiple transactions accumulate correctly

**Commits:**
- test: add daily limit check tests
- feat: implement DailyTransactionLimitChecker
- test: add limit scenario tests
- test: add midnight reset tests
- refactor: clean up limit checker code

### 2.5 Implement Authorization Code Generator
**File:** `src/main/java/com/authorizer/domain/authorization/AuthorizationCodeGenerator.java`

**Steps:**
1. Write failing test for authorization code generation
2. Create AuthorizationCodeGenerator with generate method
3. Implement code generation (12-character alphanumeric, format XXXX-XXXX-XXXX)
4. Ensure uniqueness
5. Make test pass
6. Write tests for uniqueness
7. Refactor for clean code

**Tests:**
- Test: Authorization code is generated in correct format
- Test: Authorization code is 12 characters with hyphens
- Test: Generated codes are unique
- Test: Code contains only alphanumeric characters

**Commits:**
- test: add authorization code generation tests
- feat: implement AuthorizationCodeGenerator
- test: add uniqueness tests
- refactor: clean up code generator

### 2.6 Implement Authorization Service
**File:** `src/main/java/com/authorizer/domain/authorization/AuthorizationService.java`

**Steps:**
1. Write failing test for successful authorization
2. Create AuthorizationService with authorize method
3. Integrate all validators and checkers
4. Implement authorization flow
5. Make test pass
6. Write tests for all authorization scenarios
7. Write tests for error conditions
8. Refactor for clean code

**Tests:**
- Test: Successful authorization with sufficient balance
- Test: Authorization denied for invalid card
- Test: Authorization denied for inactive card
- Test: Authorization denied for invalid amount
- Test: Authorization denied for insufficient balance
- Test: Authorization uses MEAL fallback correctly
- Test: Authorization denied for daily limit exceeded
- Test: Authorization code is generated for approved transactions
- Test: Transaction is recorded with correct status

**Commits:**
- test: add authorization service tests
- feat: implement AuthorizationService
- feat: integrate validators and checkers
- test: add authorization scenario tests
- test: add error condition tests
- refactor: clean up authorization service code

---

## Phase 3: Repository Layer

### 3.1 Implement Card Repository Interface
**File:** `src/main/java/com/authorizer/application/repository/CardRepository.java`

**Steps:**
1. Write failing test for repository interface
2. Create CardRepository interface with CRUD methods
3. Define methods: save, findById, findByNumber, update, delete
4. Make test pass
5. Refactor for clean code

**Tests:**
- Test: Repository interface is defined correctly
- Test: All required methods are present

**Commits:**
- test: add CardRepository interface tests
- feat: implement CardRepository interface

### 3.2 Implement In-Memory Card Repository
**File:** `src/main/java/com/authorizer/infrastructure/repository/InMemoryCardRepository.java`

**Steps:**
1. Write failing test for in-memory repository
2. Create InMemoryCardRepository implementing CardRepository
3. Implement CRUD operations using ConcurrentHashMap
4. Make test pass
5. Write tests for concurrent access
6. Refactor for thread safety
7. Refactor for clean code

**Tests:**
- Test: Card is saved and retrieved
- Test: Card is found by number
- Test: Card is updated correctly
- Test: Card is deleted correctly
- Test: Concurrent saves do not cause conflicts
- Test: Non-existent card returns empty

**Commits:**
- test: add in-memory repository tests
- feat: implement InMemoryCardRepository
- test: add concurrent access tests
- refactor: ensure thread safety
- refactor: clean up repository code

### 3.3 Implement Merchant Repository Interface and Implementation
**File:** `src/main/java/com/authorizer/application/repository/MerchantRepository.java`
**File:** `src/main/java/com/authorizer/infrastructure/repository/InMemoryMerchantRepository.java`

**Steps:**
1. Write failing test for merchant repository
2. Create MerchantRepository interface
3. Create InMemoryMerchantRepository implementation
4. Implement CRUD operations
5. Make test pass
6. Write tests for all operations
7. Refactor for clean code

**Tests:**
- Test: Merchant is saved and retrieved
- Test: Merchant is found by id
- Test: Merchant is updated correctly
- Test: Non-existent merchant returns empty

**Commits:**
- test: add merchant repository tests
- feat: implement MerchantRepository interface
- feat: implement InMemoryMerchantRepository
- refactor: clean up merchant repository code

### 3.4 Implement Transaction Repository Interface and Implementation
**File:** `src/main/java/com/authorizer/application/repository/TransactionRepository.java`
**File:** `src/main/java/com/authorizer/infrastructure/repository/InMemoryTransactionRepository.java`

**Steps:**
1. Write failing test for transaction repository
2. Create TransactionRepository interface
3. Create InMemoryTransactionRepository implementation
4. Implement save, findByCardId, findById methods
5. Implement 90-day retention logic
6. Make test pass
7. Write tests for retention
8. Write tests for chronological ordering
9. Refactor for clean code

**Tests:**
- Test: Transaction is saved and retrieved
- Test: Transactions are found by cardId in chronological order
- Test: Transactions older than 90 days are excluded
- Test: Transaction is found by id

**Commits:**
- test: add transaction repository tests
- feat: implement TransactionRepository interface
- feat: implement InMemoryTransactionRepository
- feat: implement 90-day retention logic
- test: add retention tests
- refactor: clean up transaction repository code

---

## Phase 4: REST API Endpoints

### 4.1 Implement Card Registration Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test for card registration endpoint
2. Create CardController with POST /cards endpoint
3. Create request DTO (CardRegistrationRequest)
4. Create response DTO (CardResponse)
5. Implement endpoint logic
6. Make test pass
7. Write tests for validation errors
8. Refactor for clean code

**Tests:**
- Test: Card is registered successfully
- Test: Response includes card details
- Test: Invalid card number returns 400
- Test: Missing required fields return 400

**Commits:**
- test: add card registration endpoint tests
- feat: implement CardController
- feat: add CardRegistrationRequest DTO
- feat: add CardResponse DTO
- test: add validation error tests
- refactor: clean up controller code

### 4.2 Implement Balance Addition Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test for balance addition endpoint
2. Add POST /cards/{cardId}/balance endpoint
3. Create request DTO (BalanceAdditionRequest)
4. Implement endpoint logic
5. Add balance limit validation (50000 per category)
6. Make test pass
7. Write tests for limit exceeded
8. Refactor for clean code

**Tests:**
- Test: Balance is added successfully
- Test: Balance limit exceeded returns 400
- Test: Invalid card returns 404
- Test: Invalid category returns 400

**Commits:**
- test: add balance addition endpoint tests
- feat: add balance addition endpoint
- feat: add BalanceAdditionRequest DTO
- feat: add balance limit validation
- test: add limit exceeded tests
- refactor: clean up controller code

### 4.3 Implement Balance Query Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test for balance query endpoint
2. Add GET /cards/{cardId}/balance/{category} endpoint
3. Create response DTO (BalanceResponse)
4. Implement endpoint logic
5. Make test pass
6. Write tests for error conditions
7. Refactor for clean code

**Tests:**
- Test: Balance is returned successfully
- Test: Invalid card returns 404
- Test: Invalid category returns 400

**Commits:**
- test: add balance query endpoint tests
- feat: add balance query endpoint
- feat: add BalanceResponse DTO
- test: add error condition tests
- refactor: clean up controller code

### 4.4 Implement Transaction Authorization Endpoint
**File:** `src/main/java/com/authorizer/api/controller/TransactionController.java`

**Steps:**
1. Write failing test for transaction authorization endpoint
2. Create TransactionController with POST /transactions endpoint
3. Create request DTO (TransactionRequest)
4. Create response DTO (TransactionResponse)
5. Implement endpoint logic using AuthorizationService
6. Make test pass
7. Write tests for all authorization scenarios
8. Write tests for error conditions
9. Refactor for clean code

**Tests:**
- Test: Transaction is authorized successfully
- Test: Transaction is denied for insufficient balance
- Test: Transaction uses MEAL fallback correctly
- Test: Transaction is denied for daily limit exceeded
- Test: Invalid card returns 404
- Test: Invalid merchant returns 404
- Test: Invalid amount returns 400

**Commits:**
- test: add transaction authorization endpoint tests
- feat: implement TransactionController
- feat: add TransactionRequest DTO
- feat: add TransactionResponse DTO
- test: add authorization scenario tests
- test: add error condition tests
- refactor: clean up controller code

### 4.5 Implement Transaction History Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test for transaction history endpoint
2. Add GET /cards/{cardId}/transactions endpoint
3. Create response DTO (TransactionHistoryResponse)
4. Implement endpoint logic
5. Apply 90-day retention filter
6. Make test pass
7. Write tests for chronological ordering
8. Refactor for clean code

**Tests:**
- Test: Transaction history is returned in chronological order
- Test: Transactions older than 90 days are excluded
- Test: Invalid card returns 404
- Test: Empty history returns empty list

**Commits:**
- test: add transaction history endpoint tests
- feat: add transaction history endpoint
- feat: add TransactionHistoryResponse DTO
- test: add chronological ordering tests
- refactor: clean up controller code

### 4.6 Implement Merchant Registration Endpoint
**File:** `src/main/java/com/authorizer/api/controller/MerchantController.java`

**Steps:**
1. Write failing test for merchant registration endpoint
2. Create MerchantController with POST /merchants endpoint
3. Create request DTO (MerchantRegistrationRequest)
4. Create response DTO (MerchantResponse)
5. Implement endpoint logic
6. Make test pass
7. Write tests for validation errors
8. Refactor for clean code

**Tests:**
- Test: Merchant is registered successfully
- Test: Response includes merchant details
- Test: Empty merchant name returns 400
- Test: Invalid category returns 400

**Commits:**
- test: add merchant registration endpoint tests
- feat: implement MerchantController
- feat: add MerchantRegistrationRequest DTO
- feat: add MerchantResponse DTO
- test: add validation error tests
- refactor: clean up controller code

### 4.7 Implement Card Status Update Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test for card status update endpoint
2. Add PUT /cards/{cardId}/status endpoint
3. Create request DTO (CardStatusUpdateRequest)
4. Implement endpoint logic
5. Make test pass
6. Write tests for error conditions
7. Refactor for clean code

**Tests:**
- Test: Card status is updated successfully
- Test: Invalid card returns 404
- Test: Invalid status returns 400

**Commits:**
- test: add card status update endpoint tests
- feat: add card status update endpoint
- feat: add CardStatusUpdateRequest DTO
- test: add error condition tests
- refactor: clean up controller code

### 4.8 Implement Card Details Endpoint
**File:** `src/main/java/com/authorizer/api/controller/CardController.java`

**Steps:**
1. Write failing test for card details endpoint
2. Add GET /cards/{cardId} endpoint
3. Implement endpoint logic
4. Make test pass
5. Write tests for error conditions
6. Refactor for clean code

**Tests:**
- Test: Card details are returned successfully
- Test: Invalid card returns 404

**Commits:**
- test: add card details endpoint tests
- feat: add card details endpoint
- test: add error condition tests
- refactor: clean up controller code

---

## Phase 5: Fraud Detection Module

### 5.1 Define Fraud Detection Interface
**File:** `src/main/java/com/authorizer/domain/fraud/FraudDetectionService.java`

**Steps:**
1. Write failing test for fraud detection interface
2. Create FraudDetectionService interface
3. Define detectFraud method
4. Make test pass
5. Refactor for clean code

**Tests:**
- Test: Fraud detection interface is defined correctly

**Commits:**
- test: add fraud detection interface tests
- feat: implement FraudDetectionService interface

### 5.2 Implement Basic Fraud Detection Rules
**File:** `src/main/java/com/authorizer/infrastructure/fraud/BasicFraudDetectionService.java`

**Steps:**
1. Write failing test for fraud detection
2. Create BasicFraudDetectionService implementation
3. Implement rule: Multiple transactions in short time (same card, same merchant, < 1 minute)
4. Implement rule: Unusual amount (deviation from card's average)
5. Make test pass
6. Write tests for each rule
7. Refactor for clean code

**Tests:**
- Test: No fraud detected for normal transaction
- Test: Fraud detected for rapid repeated transactions
- Test: Fraud detected for unusual amount
- Test: Fraud detection is decoupled from authorization

**Commits:**
- test: add fraud detection tests
- feat: implement BasicFraudDetectionService
- feat: add rapid transaction rule
- feat: add unusual amount rule
- test: add rule-specific tests
- refactor: clean up fraud detection code

### 5.3 Integrate Fraud Detection with Authorization
**File:** `src/main/java/com/authorizer/domain/authorization/AuthorizationService.java`

**Steps:**
1. Write failing test for fraud detection integration
2. Modify AuthorizationService to accept FraudDetectionService
3. Call fraud detection before authorization
4. Deny transaction if fraud detected
5. Make test pass
6. Write tests for fraud scenarios
7. Refactor for clean code

**Tests:**
- Test: Transaction denied when fraud detected
- Test: Transaction proceeds when no fraud detected
- Test: Fraud detection error does not block transaction (fail-safe)

**Commits:**
- test: add fraud detection integration tests
- feat: integrate fraud detection with authorization
- test: add fraud scenario tests
- refactor: clean up integration code

---

## Phase 6: Integration and End-to-End Tests

### 6.1 Implement End-to-End Authorization Flow Test
**File:** `src/test/java/com/authorizer/e2e/AuthorizationFlowE2ETest.java`

**Steps:**
1. Write failing test for complete authorization flow
2. Create test that registers card, adds balance, registers merchant, authorizes transaction
3. Verify all steps work together
4. Make test pass
5. Write tests for MEAL fallback flow
6. Write tests for denial flow
7. Refactor for clean code

**Tests:**
- Test: Complete authorization flow succeeds
- Test: MEAL fallback flow works end-to-end
- Test: Denial flow works end-to-end
- Test: Daily limit enforced end-to-end

**Commits:**
- test: add end-to-end authorization flow tests
- test: add MEAL fallback flow tests
- test: add denial flow tests
- refactor: clean up e2e tests

### 6.2 Implement Concurrent Transaction Test
**File:** `src/test/java/com/authorizer/e2e/ConcurrentTransactionE2ETest.java`

**Steps:**
1. Write failing test for concurrent transactions
2. Create test with multiple threads authorizing transactions
3. Verify balance updates are atomic
4. Verify no race conditions
5. Make test pass
6. Refactor for clean code

**Tests:**
- Test: Concurrent transactions do not cause balance inconsistencies
- Test: Concurrent transactions are processed sequentially per card

**Commits:**
- test: add concurrent transaction tests
- refactor: clean up concurrent tests

### 6.3 Implement API Integration Tests
**File:** `src/test/java/com/authorizer/integration/ApiIntegrationTest.java`

**Steps:**
1. Write failing test for API integration
2. Use TestRestTemplate or WebTestClient
3. Test all endpoints with real HTTP calls
4. Verify request/response serialization
5. Make test pass
6. Write tests for all endpoints
7. Refactor for clean code

**Tests:**
- Test: POST /cards integration
- Test: POST /cards/{cardId}/balance integration
- Test: GET /cards/{cardId}/balance/{category} integration
- Test: POST /transactions integration
- Test: GET /cards/{cardId}/transactions integration
- Test: POST /merchants integration
- Test: PUT /cards/{cardId}/status integration
- Test: GET /cards/{cardId} integration

**Commits:**
- test: add API integration tests
- test: add endpoint-specific integration tests
- refactor: clean up integration tests

---

## Implementation Notes

### Branch Strategy
- Each phase is implemented in a separate feature branch
- Branch naming convention: `feature/{description}`
- After phase completion, use @workflow:pepare-pr to create PR and merge to main
- Do not use feature branch after merge (per global rules)
- Start next phase from updated main branch

### Commit Strategy
- Follow TDD: Write failing test first, then implementation using @skills:tdd-expert
- Make granular commits for each sub-task using @workflow:pre-commit
- Use conventional commit format as in @workflow:commit-message-convention
- Each commit should be independently testable
- Commit frequently to avoid large diffs and avoid big commits

### Testing Strategy
- Write failing test before implementation (TDD) @skills:tdd-expert
- Unit tests for individual components
- Integration tests for cross-component interactions
- End-to-end tests for complete pipeline execution
- Use Testcontainers for integration testing (if database added later)
- All tests must pass before commit
- All linting must pass before commit
- Before commit, invoke @workflow:pre-commit

### Code Quality Standards
- Maintain Hexagonal Architecture pattern
- Follow Java best practices (clean code, SOLID principles)
- Ensure all tests pass before committing
- Use conventional commit format as in @workflow:commit-message-convention
- Update documentation with each phase
- Follow global rules for branch management
- Always follow @rules:cascade-response-spec

### Dependencies Between Phases
- Phase 0: No dependencies (prerequisite)
- Phase 1: Depends on Phase 0
- Phase 2: Depends on Phase 1
- Phase 3: Depends on Phase 1
- Phase 4: Depends on Phase 2, Phase 3
- Phase 5: Depends on Phase 2
- Phase 6: Depends on Phase 4

### Risk Mitigation
- Implement features incrementally
- Maintain backward compatibility where possible
- Provide rollback mechanisms for critical changes
- Monitor for regressions after each phase
- Keep phases small and focused

### Success Criteria Check
- [ ] All domain models are implemented with proper validation
- [ ] Authorization service implements all business rules including MEAL fallback
- [ ] Daily transaction limit is enforced correctly
- [ ] All REST API endpoints are functional
- [ ] Fraud detection is decoupled and functional
- [ ] All unit tests pass
- [ ] All integration tests pass
- [ ] All end-to-end tests pass
- [ ] Code follows hexagonal architecture
- [ ] Documentation is updated

## Authorization Required

This implementation plan is ready for review. Please authorize before beginning implementation of Phase 0.
