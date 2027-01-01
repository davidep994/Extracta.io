# Extracta — Swiss Invoice AI Intake

Extracta receives invoice PDFs, extracts structured data with a local AI model, validates the result with deterministic Swiss business rules and prepares it for human review before export to accounting workflows. Approved invoices can be sent directly to RechnungPilot, where they become idempotent draft invoices.

**AI extracts. Rules validate. Humans approve.**

![CI](https://github.com/davidep994/Extracta.io/actions/workflows/ci.yml/badge.svg)

> Status: complete portfolio product, live at https://extracta.davidepinna.dev with tenant isolation, Swiss MWST and IBAN validation, human review and an Angular dashboard.

## Current Capabilities

- PDF invoice upload and text extraction with PDFBox
- Structured invoice extraction through Spring AI and Ollama
- Asynchronous document processing with retry and stuck-document recovery
- PostgreSQL persistence for invoices and invoice lines
- Company registration, BCrypt login and JWT with company and role claims
- Tenant-isolated invoices and extraction tasks
- Owner/reviewer member management and audit log
- Flyway-managed PostgreSQL schema
- Deterministic Swiss validation with score and persisted issues
- Human review, tracked corrections, approval and rejection
- JSON and CSV export
- One-click, idempotent send to RechnungPilot for approved invoices
- Docker, GitHub Actions CI and 17 automated tests

## Target Architecture

```text
Invoice PDF
    |
    v
Document intake -> SHA-256 deduplication -> async extraction task
    |
    v
Spring AI / Ollama structured extraction
    |
    v
Deterministic validation
  - line totals and invoice total
  - Swiss MWST rates
  - IBAN / QR-IBAN check digits
  - QRR / SCOR references
  - dates and currency
    |
    v
Human review queue -> correction -> approval
    |
    v
JSON / CSV export or direct send -> RechnungPilot draft invoice
```

## Tech Stack

- Java 21
- Spring Boot
- Spring AI with Ollama
- Spring Security and JWT
- Spring Data JPA and PostgreSQL
- Apache PDFBox
- Docker Compose
- Angular dashboard

## Local Development

Prerequisites:

- Java 21
- Docker Desktop
- Ollama with a chat model available locally

Copy `.env.example` to `.env` and set local values. Never commit real credentials or real customer invoices.

Start the database:

```powershell
docker compose up -d
```

Run the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Compile without running tests:

```powershell
.\mvnw.cmd -DskipTests compile
```

## Frontend

```powershell
cd frontend
npm install
npm start
```

Open `http://localhost:4200`. The dashboard talks to the backend on `http://localhost:8081` during local development.

## Screenshots

### Dashboard

![Extracta dashboard](docs/screenshots/dashboard.png)

### Human review

![Extracta human review](docs/screenshots/review.png)

## Live demo

**https://extracta.davidepinna.dev**

Demo login is pre-filled. The public demo uses a deterministic demo extractor and synthetic data because the hosted backend does not run a local Ollama model. The complete local setup uses Spring AI with Ollama.

## Roadmap

- [x] Phase 0: remove published credentials and hardcoded login
- [x] Phase 1: professional foundations, README and CI
- [x] Phase 2: users, companies, roles and tenant isolation
- [x] Phase 3: reliable document intake and async processing
- [x] Phase 4: Swiss validation rules and extraction regression tests
- [x] Phase 5: human review queue and export
- [x] Phase 6: Angular dashboard
- [x] Phase 7: deployment and portfolio release

## RechnungPilot Integration

Approved documents show a **Send to RechnungPilot** action. Extracta logs in to RechnungPilot with service credentials from environment variables and posts the approved invoice to its authenticated import endpoint. RechnungPilot creates the customer when needed and stores the invoice as a draft; repeating the send returns the existing draft instead of creating a duplicate.

Required Extracta environment variables:

```text
RECHNUNGPILOT_BASE_URL=https://invoices.davidepinna.dev
RECHNUNGPILOT_EMAIL=<service-account-email>
RECHNUNGPILOT_PASSWORD=<service-account-password>
```

## Privacy

Demo and test data must be synthetic. The AI proposes extracted values; deterministic rules validate them and a person approves the invoice before export.

## Author

Davide Pinna — Java and Spring Boot developer in Zürich.
