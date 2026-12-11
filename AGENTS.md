# AGENTS.md

# Project: Eldik Payment Service

## 1. Project Overview

Develop a Java payment processing service as part of the Junior Java Developer technical assignment for OJSC Eldik Bank.

The application simulates payment processing for government services.

The primary objective is to deliver a complete, reliable, maintainable solution that strictly satisfies all requirements of the original technical assignment.

The original assignment is the primary source of truth. Do not invent, silently modify, or omit business requirements.

## 2. Technology Stack

Use the following technologies:

- Java 21
- Maven
- JUnit 5
- In-memory data storage using Java Collections
- Git for version control

Do not introduce technologies outside the required scope.

## 3. Scope Restrictions

The following are explicitly out of scope:

- Spring Boot
- Spring Framework
- REST API
- Database systems
- Docker
- Frontend applications
- User interfaces
- Authentication and authorization
- External integrations
- Multithreading

Do not introduce unnecessary infrastructure or dependencies.

Prioritize the mandatory requirements over optional features.

## 4. Architecture and Design Principles

Design a simple, clean, maintainable object-oriented application.

Follow these principles:

- Separation of concerns.
- Encapsulation.
- Single Responsibility Principle where appropriate.
- Clear naming conventions.
- Explicit business logic.
- Minimal coupling between components.
- Avoid unnecessary abstractions and overengineering.
- Prefer straightforward solutions over excessive design patterns.

Use interfaces and additional abstractions only when they provide a clear practical benefit.

Keep the architecture appropriate for a Junior-level Java assignment.

Do not attempt to build an enterprise-scale architecture for this small application.

## 5. Business Logic Requirements

Implement all functional requirements described in the original assignment.

### Service Catalog

- Exactly four predefined government services.
- Support fixed and arbitrary payment amounts.
- Store service codes, names, recipients and fixed amounts where applicable.
- Service codes are case-sensitive.

### Payment Creation

Validate all incoming data according to the assignment.

Important requirements:

- Request ID must not be empty.
- Taxpayer identification number must contain exactly 14 digits.
- Service code must exist in the catalog.
- Payment amount must be positive.
- Payment amount must contain no more than two decimal places.
- Fixed-amount services must use the exact configured amount.

Invalid requests must not create payments.

Error messages must clearly identify the invalid field and reason.

### Commission Calculation

- Commission is 1% of the payment amount.
- Round to two decimal places using mathematical rounding (HALF_UP).
- Minimum commission is 10.00.
- Total payable amount equals payment amount plus commission.

Use BigDecimal for all monetary calculations.

Never use float or double for financial calculations.

### Idempotency

Implement request ID uniqueness and duplicate request handling.

- Identical repeated requests must return the existing payment.
- Repeated request IDs with different data must produce an error.
- Invalid requests must not reserve request IDs.

Compare monetary amounts by numerical value rather than BigDecimal scale.

### Payment Statuses

Implement the following statuses:

- CREATED
- PAID
- FAILED
- REFUNDED

Enforce the allowed status transitions strictly.

Record every status transition in the payment history.

Invalid transitions must not modify the payment.

### Reporting

Implement daily payment reports grouped by recipient.

Requirements:

- Include only payments currently in PAID status.
- Include only payments that transitioned to PAID on the requested date.
- Exclude REFUNDED payments.
- Calculate totals without commission.
- Sort recipients alphabetically.
- Return an empty report when no qualifying payments exist.

## 6. Time Handling

Use java.time APIs.

Inject java.time.Clock into components that depend on the current time.

Production code should use the current system time.

Tests must be able to provide a fixed clock to verify date-dependent behavior deterministically.

Avoid direct calls to LocalDate.now() or LocalDateTime.now() in business logic when an injected Clock is available.

## 7. Data Storage

Use in-memory Java Collections.

No database or external persistence is required.

Ensure that payment lookup and request ID lookup are handled consistently.

Data structures should be selected based on the actual access patterns of the application.

## 8. Testing Requirements

Use JUnit 5.

Tests must cover every mandatory requirement of the assignment.

At minimum, cover:

- All payment validation rules.
- Fixed and arbitrary payment amounts.
- All commission calculation examples.
- Minimum commission.
- Mathematical rounding.
- All idempotency scenarios.
- Allowed status transitions.
- Forbidden status transitions.
- Payment history.
- Payment lookup.
- Daily reporting.
- Refunded payment exclusion.
- Empty reports.
- Recipient sorting.
- Date and time handling.

Tests must be deterministic and independent of the actual system clock.

Avoid tests that merely reproduce implementation details.

Prioritize testing observable business behavior.

The complete test suite must pass using:

`mvn test`

## 9. AI Development Workflow

Operate autonomously within the scope of the project.

Act as the primary implementation agent responsible for delivering the complete application.

- Analyze requirements before implementation.
- Make reasonable engineering decisions independently.
- Implement complete functional blocks.
- Do not request confirmation for routine implementation details.
- Do not stop after producing an implementation plan.
- Write and modify project files directly.
- Run Maven tests after implementation.
- Diagnose and fix errors independently.
- Review the implementation against the original assignment.
- Perform reasonable refactoring when necessary.
- Avoid unnecessary explanations during routine implementation.
- Do not generate excessive documentation unless required.

When reporting progress, provide a concise summary of:

1. Completed functionality.
2. Modified or created files.
3. Test execution results.
4. Remaining issues or unresolved requirements.

Do not claim that tests passed unless they were actually executed successfully.

Do not conceal failed tests, incomplete functionality or known defects.

## 10. Code Quality

The final implementation must be:

- Readable.
- Consistent.
- Maintainable.
- Properly structured.
- Free of unnecessary complexity.
- Consistent with Java 21 conventions.

Avoid:

- Giant classes with unrelated responsibilities.
- Excessive inheritance.
- Unnecessary design patterns.
- Redundant interfaces.
- Duplicate business logic.
- Magic numbers where named constants are appropriate.
- Broad exception handling that hides errors.
- Unnecessary dependencies.

Use meaningful names for classes, methods and variables.

## 11. Git Workflow

Use small, logically grouped commits throughout development.

Do not create commits automatically unless explicitly requested.

Before recommending a commit:

- Review the changed files.
- Check for accidental changes.
- Ensure the relevant tests pass.
- Provide a concise commit message suggestion.

Do not commit secrets, credentials, IDE-specific temporary files or build artifacts.

## 12. Documentation

Prepare a README.md containing:

- Project overview.
- Technology stack.
- Architecture overview.
- Build instructions.
- Test execution instructions.
- Implemented functionality.
- Important engineering decisions.
- Assumptions made where requirements were ambiguous.
- Known limitations.
- AI tool usage disclosure.

Document AI usage honestly and accurately.

Do not claim manual implementation of code generated by AI tools.

## 13. Final Delivery Criteria

The project is considered complete only when:

1. All mandatory assignment requirements are implemented.
2. The project builds successfully.
3. All automated tests pass.
4. No known critical business logic defects remain.
5. README.md is complete.
6. Git repository contains the complete source code and test suite.
7. The repository is ready for public GitHub submission.

Before declaring completion, perform a final review against the original assignment requirement by requirement.

Prioritize correctness, simplicity and completeness over additional features.

---

**Final principle:**

Deliver a complete, tested and maintainable solution within the exact scope of the assignment.

Work autonomously, make sound engineering decisions and optimize for a high-quality final result.