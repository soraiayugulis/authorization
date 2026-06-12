# Credit Card Sales Authorizer API Specification

## Overview
A multi-service credit card authorizer API that manages transaction authorization based on benefit categories. The system authorizes transactions by validating card balances against specific merchant categories, ensuring funds are used according to their designated purpose (food, meal, transportation, etc.).

## Status
Planning

## Scope

### Included
- Card registration with multiple benefit categories
- Balance management per category
- Merchant classification by category
- Transaction authorization based on category and available balance
- Transaction history tracking
- Category-specific balance queries

### NOT in Scope
- Card issuance
- Payment processing/settlement
- User authentication
- Card physical management
- Recurring transactions
- Refunds
- Chargebacks
- Multi-factor authentication
- International transactions

## Facts

### Fact 1: Card Registration
Given valid card data with benefit categories
When card registration is requested
Then card is created with unique identifier
And each category has initial balance of zero
And card status is ACTIVE

### Fact 2: Balance Addition
Given active card and category
When balance is added to category
Then category balance increases by exact amount
And transaction record is created
And operation timestamp is recorded

### Fact 3: Successful Authorization
Given active card with sufficient category balance
When transaction is requested with matching merchant category
Then transaction is authorized
And category balance decreases by transaction amount
And authorization code is generated
And transaction is recorded with APPROVED status

### Fact 4: Insufficient Balance Authorization
Given active card with insufficient category balance
When transaction is requested
Then transaction is denied
And authorization fails with INSUFFICIENT_BALANCE error
And category balance remains unchanged
And transaction is recorded with DENIED status

### Fact 5: Invalid Card Authorization
Given non-existent or inactive card
When transaction is requested
Then transaction is denied
And authorization fails with INVALID_CARD error
And no balance changes occur

### Fact 6: Category Fallback Authorization
Given card with insufficient balance in MEAL category
When transaction is requested for MEAL merchant
Then system checks FOOD category balance
If FOOD has sufficient balance: transaction is authorized from FOOD
If FOOD insufficient: system checks GENERAL category balance
If GENERAL has sufficient balance: transaction is authorized from GENERAL
If GENERAL insufficient: transaction is denied with INSUFFICIENT_BALANCE error
And balance is deducted from the category that provided the funds

### Fact 7: Direct Category Authorization
Given card with sufficient balance in category
When transaction is requested for merchant in same category
Then transaction is authorized from that category
And category balance decreases by transaction amount
And authorization code is generated
And transaction is recorded with APPROVED status

### Fact 8: Merchant Classification
Given merchant registration data
When merchant is registered
Then merchant is assigned to exactly one category
And merchant receives unique identifier
And merchant status is ACTIVE

### Fact 9: Balance Query
Given active card
When balance is queried for category
Then current balance for category is returned
And query timestamp is recorded

### Fact 10: Transaction History Query
Given card with transactions
When transaction history is requested
Then all transactions for card are returned in chronological order
And each transaction includes amount, category, status, and timestamp
And history is retained for 90 days

### Fact 11: Card Deactivation
Given active card
When card deactivation is requested
Then card status changes to INACTIVE
And all pending authorizations are denied
And existing transaction history remains accessible

## Rules

### Rule 1: Card Number Validation
Input: card number string
Pre-condition: none
Output: validation result
- If card number is null or empty: validation fails
- If card number length != 16 digits: validation fails
- If card number contains non-numeric characters: validation fails
- Otherwise: validation succeeds

### Rule 2: Transaction Amount Validation
Input: transaction amount
Pre-condition: none
Output: validation result
- If amount <= 0: validation fails with INVALID_AMOUNT error
- If amount > 10000: validation fails with AMOUNT_EXCEEDED error
- Otherwise: validation succeeds

### Rule 3: Category Balance Check with Fallback
Input: card ID, category, transaction amount
Pre-condition: card exists and is active
Output: authorization eligibility and source category
- If category balance >= transaction amount: authorization eligible from requested category
- If category is MEAL and balance < transaction amount: check FOOD balance
  - If FOOD balance >= transaction amount: authorization eligible from FOOD
  - If FOOD balance < transaction amount: check GENERAL balance
    - If GENERAL balance >= transaction amount: authorization eligible from GENERAL
    - If GENERAL balance < transaction amount: authorization denied with INSUFFICIENT_BALANCE
- If category is not MEAL and balance < transaction amount: authorization denied with INSUFFICIENT_BALANCE

### Rule 4: Merchant Category Mapping
Input: merchant ID
Pre-condition: merchant exists
Output: category
- Merchant is mapped to exactly one category from: FOOD, MEAL, TRANSPORTATION, CULTURE, PHARMACY, GENERAL
- Category cannot be changed after merchant registration

### Rule 5: Authorization Code Generation
Input: transaction request
Pre-condition: transaction is approved
Output: authorization code
- Authorization code is 12-character alphanumeric string
- Code is unique per transaction
- Code format: XXXX-XXXX-XXXX

### Rule 6: Concurrent Transaction Handling
Input: multiple transactions for same card
Pre-condition: transactions processed simultaneously
Output: transaction results
- Transactions are processed sequentially per card
- Balance updates are atomic
- No race conditions on balance updates

### Rule 7: Category Balance Limits
Input: category, balance amount
Pre-condition: card exists
Output: balance update result
- Maximum balance per category: 50000
- If addition would exceed limit: update fails with BALANCE_LIMIT_EXCEEDED
- If addition within limit: update succeeds

### Rule 8: Daily Transaction Limit
Input: card ID, transaction amount
Pre-condition: card exists and is active
Output: authorization eligibility
- Daily transaction limit: 2000 per card
- If total daily transactions + current amount > 2000: authorization denied with DAILY_LIMIT_EXCEEDED
- Daily total resets at midnight
- If within limit: authorization proceeds with balance check

## Test Cases

### TC-001: Card Registration
Maps to: Fact 1
Test: `should create card with unique id when valid data provided`

### TC-002: Balance Addition
Maps to: Fact 2
Test: `should increase category balance when amount added`

### TC-003: Successful Authorization
Maps to: Fact 3
Test: `should authorize transaction when sufficient balance exists`

### TC-004: Insufficient Balance
Maps to: Fact 4
Test: `should deny transaction when balance insufficient`

### TC-005: Invalid Card
Maps to: Fact 5
Test: `should deny transaction when card does not exist`

### TC-006: MEAL to FOOD Fallback
Maps to: Fact 6
Test: `should authorize from FOOD when MEAL insufficient and FOOD has balance`

### TC-007: MEAL to GENERAL Fallback
Maps to: Fact 6
Test: `should authorize from GENERAL when MEAL and FOOD insufficient but GENERAL has balance`

### TC-008: MEAL Insufficient All Categories
Maps to: Fact 6
Test: `should deny when MEAL, FOOD, and GENERAL all insufficient`

### TC-009: Direct Category Authorization
Maps to: Fact 7
Test: `should authorize from requested category when sufficient balance exists`

### TC-010: Merchant Registration
Maps to: Fact 8
Test: `should register merchant with category when valid data provided`

### TC-011: Balance Query
Maps to: Fact 9
Test: `should return current balance when category queried`

### TC-012: Transaction History
Maps to: Fact 10
Test: `should return all transactions in chronological order when history requested`

### TC-013: Card Deactivation
Maps to: Fact 11
Test: `should change card status to inactive when deactivation requested`

### TC-014: Invalid Card Number
Maps to: Rule 1
Test: `should reject card registration when number has invalid format`

### TC-015: Invalid Transaction Amount
Maps to: Rule 2
Test: `should reject transaction when amount is zero or negative`

### TC-016: Balance Limit Exceeded
Maps to: Rule 7
Test: `should reject balance addition when exceeds category limit`

### TC-017: Daily Transaction Limit Exceeded
Maps to: Rule 8
Test: `should deny transaction when daily limit exceeded`

## Edge Cases

- Transaction amount exactly equals available balance
- Balance at maximum limit (50000)
- Transaction amount at maximum (10000)
- Card with zero balance in all categories
- Merchant with special characters in name
- Multiple transactions for same card in rapid succession
- Balance query for non-existent category on card
- Transaction history for card with no transactions
- MEAL transaction with exactly zero balance but FOOD has balance
- MEAL transaction with zero balance, FOOD has zero, GENERAL has exact amount
- Daily transaction exactly at limit (2000)
- Transaction history older than 90 days

## Error Conditions

- Card not found (CARD_NOT_FOUND)
- Card inactive (CARD_INACTIVE)
- Merchant not found (MERCHANT_NOT_FOUND)
- Invalid card number format (INVALID_CARD_NUMBER)
- Invalid transaction amount (INVALID_AMOUNT)
- Insufficient balance (INSUFFICIENT_BALANCE)
- Balance limit exceeded (BALANCE_LIMIT_EXCEEDED)
- Amount limit exceeded (AMOUNT_EXCEEDED)
- Concurrent modification conflict (CONCURRENT_MODIFICATION)
- Daily transaction limit exceeded (DAILY_LIMIT_EXCEEDED)

## Constraints

### Technical Constraints
- API response time < 200ms for authorization requests
- Support 1000 concurrent transactions
- Data persistence required (transaction durability)
- Balance updates must be atomic
- Authorization codes must be unique

### Business Constraints
- Maximum 6 benefit categories per card
- Maximum balance per category: 50000
- Maximum transaction amount: 10000
- Minimum transaction amount: 0.01
- Card number must be exactly 16 digits
- Merchant belongs to exactly one category
- Daily transaction limit per card: 2000
- Transaction history retention: 90 days
- Category fallback: MEAL → FOOD → GENERAL (for MEAL transactions only)

### Categories
- FOOD: Restaurants, grocery stores, food delivery
- MEAL: Meal vouchers, specific meal providers
- TRANSPORTATION: Public transport, ride-sharing, fuel
- CULTURE: Books, movies, theaters, museums
- PHARMACY: Pharmacies, health products
- GENERAL: General retail (fallback category)

## Open Questions

1. Should the system support partial authorizations (authorize less than requested amount)? **NO**
2. Should there be a daily transaction limit per card? **YES - 2000**
3. Should the system support recurring/subscription transactions? **NO**
4. Should there be a time-based category validity (e.g., meal only during lunch hours)? **NO**
5. Should the system support category transfers between cards? **NO**
6. Should transaction history have a retention period? **YES - 90 days (if not too complex)**
7. Should the system support merchant category reclassification? **NO**
8. Should there be fraud detection rules? **YES - decoupled implementation**
9. Should the system support international currency conversion? **NO**
10. Should there be a PIN/biometric verification requirement? **NO**

## Data Models

### Card
- id: String (unique identifier)
- number: String (16 digits)
- holderName: String
- status: ACTIVE | INACTIVE
- categories: Map<Category, Balance>
- createdAt: DateTime
- updatedAt: DateTime

### Balance
- amount: BigDecimal
- lastUpdated: DateTime

### Transaction
- id: String (unique identifier)
- cardId: String
- merchantId: String
- amount: BigDecimal
- category: Category (requested category)
- sourceCategory: Category (actual category used for balance)
- status: APPROVED | DENIED
- authorizationCode: String (nullable)
- rejectionReason: String (nullable)
- createdAt: DateTime

### Merchant
- id: String (unique identifier)
- name: String
- category: Category
- status: ACTIVE | INACTIVE
- createdAt: DateTime

### Category (Enum)
- FOOD
- MEAL
- TRANSPORTATION
- CULTURE
- PHARMACY
- GENERAL

## API Endpoints

### POST /cards
Register a new card

### POST /cards/{cardId}/balance
Add balance to a specific category

### GET /cards/{cardId}/balance/{category}
Query balance for a specific category

### POST /transactions
Authorize a transaction

### GET /cards/{cardId}/transactions
Get transaction history for a card

### POST /merchants
Register a new merchant

### PUT /cards/{cardId}/status
Update card status (activate/deactivate)

### GET /cards/{cardId}
Get card details
