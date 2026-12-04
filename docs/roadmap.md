# 🗺️ Master Engineering & Product Roadmap: College ERP & Parent Ecosystem

> **Version**: 1.0 (College Parent-First Edition)  
> **Timeline**: 20 Days (3 Weeks Hyper-Sprint)  
> **Target Platforms**: School/College Admin & Faculty Web Portal (Next.js 15) + Parent Mobile App (Flutter Android/iOS) + Enterprise Backend (Java Spring Boot 3 + PostgreSQL 16 + Redis)

---

## 1. Executive Summary & Strategic Vision

This roadmap defines the end-to-end 20-day build plan for a **Multi-Tenant College ERP & Parent Communication Ecosystem**. Modeled directly on the proven parent-portal flow of modern educational apps (`com.nskparent` architecture), this platform adapts every workflow to **Colleges & Universities** (Engineering, Arts & Science, Polytechnic, Nursing) while fixing critical legacy gaps—most notably **Parent-Initiated Leave & On-Duty (OD) Approvals**, **Hour-by-Hour Attendance & 75% Shortage Alerts**, **CIA/Semester GPA & Arrear Transparency**, and **1-Click UPI College Fee Payments**.

### 👥 Primary Design Principle: Parent-First College Model
* **Parent / Guardian** is the primary mobile app user with full oversight of their ward's daily attendance (hourly bunk alerts), internal & semester marks, arrear status, and fee dues.
* **College Staff (Admin, Principal, CoE, HOD, Faculty/Mentor, Accounts)** operate through a high-speed Web Dashboard.

---

## 2. System Architecture & Technology Stack

```mermaid
flowchart TD
    subgraph Clients["1. Client Applications"]
        WebPortal["🏫 College Web Dashboard\nNext.js 15 + TypeScript\nTailwind + shadcn/ui + AG Grid"]
        ParentApp["📱 Parent Mobile App\nFlutter 3.x (Android & iOS)\nBLoC / Riverpod + Drift SQLite"]
    end

    subgraph Edge["2. Ingress & Security"]
        Gateway["🛡️ API Gateway / Reverse Proxy\nNGINX / Kong (SSL, Rate Limit, Tenant Header)"]
    end

    subgraph Backend["3. Enterprise Application Core"]
        SpringAPI["⚙️ Core ERP Monolith\nJava 21 (Virtual Threads) + Spring Boot 3\nSpring Security + Hibernate Multi-Tenancy"]
        AsyncWorker["🔔 Async Notification & PDF Engine\nSpring Events / Redis Stream + Firebase Admin SDK"]
    end

    subgraph Storage["4. Persistence & Cloud Services"]
        Postgres[("🐘 Master Database\nPostgreSQL 16 + RLS + PgBouncer")]
        Redis[("⚡ Cache & Session Store\nRedis 7 (OTP, Sessions)")]
        S3[("📦 Object Storage\nAWS S3 / Cloudflare R2\n(PDF Marksheets, Receipts, Circulars)")]
        PayGW["💳 Payment Gateways\nRazorpay / Cashfree (UPI + Webhooks)"]
    end

    WebPortal --> Gateway
    ParentApp --> Gateway

    Gateway --> SpringAPI
    SpringAPI --> Postgres
    SpringAPI --> Redis
    SpringAPI --> S3
    SpringAPI --> PayGW
    SpringAPI --> AsyncWorker
    AsyncWorker --> ParentApp
```

### Why This Stack?
1. **Java 21 + Spring Boot 3**: Virtual Threads handle morning attendance/login spikes with low RAM overhead; strict `@Transactional` ACID isolation protects financial fee ledgers and webhooks.
2. **PostgreSQL 16 + Row-Level Security (RLS)**: Enforces strict multi-college data isolation at the database engine level (`college_id`).
3. **Redis 7**: Sub-millisecond OTP validation and session caching.
4. **Next.js 15 + TanStack/AG Grid**: Rapid Excel-like bulk student/marks entry and approval inboxes for faculty and CoE.
5. **Flutter 3.x + Vector SVG Icons**: Single codebase targeting Android & iOS with `< 10 MB` optimized release footprint and offline SQLite caching.

---

## 3. Scope Boundaries (V1.0 vs V1.1)

```mermaid
flowchart LR
    subgraph V1["✅ V1.0 Launch Scope (Days 1–20)"]
        M1["Multi-Tenant Campus, Dept & Sem Hierarchy"]
        M2["Parent OTP Auth + 1-Tap Ward Switcher"]
        M3["Hour-by-Hour Attendance + 75% Bunk Alerts"]
        M4["Parent Leave & On-Duty (Mentor -> HOD)"]
        M5["CIA, Semester GPA/CGPA, Arrears & PDF Grade Sheet"]
        M6["College Fee Hub (Razorpay UPI + PDF Receipts)"]
        M7["Circulars, Timetable, Assignments & Library"]
        M8["Mentor Directory & Parent Grievance Desk"]
    end

    subgraph V11["⏳ V1.1 Fast-Follow (Post-Day 20)"]
        F1["Hostel Mess Menu & Biometric Gate Integration"]
        F2["Interactive Online MCQ Assessment Engine"]
        F3["Media Lounge Video Streaming & Voice Waveforms"]
    end
```

---

## 4. Execution Workflow: Code-First, Parallel Testing & Just-in-Time Non-Code Tasks

This roadmap follows three strict engineering operating rules:
1. **Coding First:** Every day begins immediately with implementation using local containerized dependencies (Docker Compose: PostgreSQL 16, Redis 7, MinIO) and sandbox/dev adapters. Engineering never blocks on external paperwork.
2. **Parallel Testing (Continuous QA):** Automated tests are written and run *alongside* each feature on the same day—never deferred to the end of the sprint:
   * **Backend:** JUnit 5 + Testcontainers (Postgres 16 / Redis 7), Spring `MockMvc`/WebTestClient integration tests, and PostgreSQL RLS tenant-isolation assertions.
   * **Web Portal:** TypeScript type-checks, component tests, and Playwright E2E flows per module.
   * **Mobile App:** Flutter unit/BLoC-Riverpod provider tests, widget tests, and offline Drift SQLite tests.
3. **Just-in-Time Non-Coding Tasks (Only When Necessary):** External setups (KYC, DLT, cloud provisioning, API keys, store accounts) are triggered *only* when a feature actually requires them (accounting for approval lead time), rather than crowding Day 1 or piling up on Day 20.

### Just-in-Time Non-Coding Trigger Schedule

| Non-Coding Task | Local Dev Fallback (No Blocker) | Trigger Point (When Necessary) | Why Here |
| :--- | :--- | :--- | :--- |
| **Razorpay / Cashfree KYC** | Sandbox/Test keys in `.env` (Days 11–18) | **Day 14–15** (after Fee/Webhook code works in Sandbox) | 3–5 business day KYC completes in time for Day 20 live cutover without delaying Week 1–2 coding. |
| **TRAI DLT / SMS Template** | Redis dev OTP log / mock sender (Days 3–14) | **Day 14–15** (before Mobile OTP integration) | 3–5 day DLT approval lands before Day 20 production verification. |
| **Firebase Project (FCM)** | Mock notification log / local event test | **Day 13** (when implementing FCM push worker) | Instant setup right when Async FCM Worker is coded and tested. |
| **Cloud Infra (DB/Redis/S3/Vercel)** | Docker Compose (Postgres 16, Redis, MinIO) | **Day 17–18** (once core Web + API modules are tested) | Avoids paying for/maintaining idle cloud infra early while allowing staging validation before Day 20. |
| **Sentry DSNs** | Structured local logs | **Day 18–19** (when wiring observability) | Instant self-serve keys fetched right when telemetry is wired. |
| **Play Console / Apple Developer** | Debug builds & signed local `app-release.apk` | **Day 18+** (only if distributing via Play Store / TestFlight) | Physical hardware testing uses direct signed APK; store accounts are only needed for store release. |

---

## 5. Master 20-Day Execution Matrix

### 🗓️ Week 1 (Days 1–7): Foundation, Multi-Tenant Core & College Web Portal

| Day | Focus Area | Morning (AM) Coding Tasks | Afternoon / Evening (PM) Coding Tasks | Parallel Testing & Just-in-Time Deliverable |
| :--- | :--- | :--- | :--- | :--- |
| **Day 1** | **Infra & College DB Schema** | Spin up Docker Compose (Postgres 16, Redis 7, MinIO). Author Flyway SQL migrations for `colleges`, `programs`, `departments`, `batches`, `semesters`, `courses`, `users`, `students`, `parents`, `student_parent_map`. | Configure PostgreSQL Row-Level Security (RLS) policies on `college_id` and add B-Tree composite indexes on `(college_id, reg_no)` and `(college_id, parent_phone)`. | **Parallel Test:** Automated SQL/Testcontainers migration & RLS isolation tests verify College A cannot read College B rows. |
| **Day 2** | **Spring Boot 3 Core** | Scaffold Java 21 + Spring Boot 3.3+ project (`pom.xml` with Web, JPA, Security, Validation, Flyway, Redis, OpenAPI/Swagger). Enable `spring.threads.virtual.enabled=true`. | Implement `TenantContext` + `TenantInterceptor` (extracts `X-College-ID` / domain), standardized `ApiResponse<T>` wrapper, and `@RestControllerAdvice` global exception handler. | **Parallel Test:** `MockMvc` integration tests verify `/api/v1/health`, Swagger UI, and missing/invalid `X-College-ID` rejection. |
| **Day 3** | **Auth & RBAC Engine** | Build OTP Auth service (`POST /auth/send-otp`, `POST /auth/verify-otp`) backed by Redis 5-min TTL + rate limiting (max 3 attempts) using dev/log OTP sender. Build Staff Email/Password login. | Implement Spring Security 6 stateless JWT filter + Refresh Token rotation + RBAC roles (`SUPER_ADMIN`, `COLLEGE_ADMIN`, `COE`, `HOD`, `FACULTY`, `ACCOUNTS`, `PARENT`). | **Parallel Test:** Integration test suite verifies all role logins, OTP rate limits, token refresh, and `403` on cross-role/cross-tenant calls. |
| **Day 4** | **Admin Web: Campus Setup** | Initialize Next.js 15 (App Router, TypeScript), Tailwind CSS, `shadcn/ui`, Zustand, and TanStack Query. Build responsive Admin shell (Sidebar, College Header, Dark/Light mode). | Build Campus Branding page (Logo upload, colors, college info) and CRUD UIs for **Degrees/Programs** (B.E/B.Sc), **Departments** (CSE/ECE), **Batches** (2024–2028), and **Semesters** (1–8). | **Parallel Test:** `tsc`/lint checks + Playwright E2E smoke test verifies Admin login, branding update, and department/batch CRUD. |
| **Day 5** | **Bulk Student & Faculty Registry** | Implement Apache POI Excel/CSV bulk importer (`POST /admin/students/import`) parsing `RegNo, RollNo, Name, Dept, Batch, Sem, ParentPhone, Email` with line-by-line validation report. | Build searchable/filterable Student & Faculty Registry tables in Next.js using TanStack Table/AG Grid. Implement **Course & Elective Allocation** UI per Semester. | **Parallel Test:** Backend benchmark & unit tests import 500+ rows in `< 3s` and verify duplicate/invalid phone error handling. |
| **Day 6** | **Timetable, Calendar & S3** | Implement S3-compatible (MinIO local) pre-signed URL upload & download service for PDFs and images. | Build **Hour-by-Hour Timetable Grid Builder** (Mon–Sat, Hours 1–8 mapped to Course + Faculty) and **College Academic Calendar** CRUD (Holidays, CIA dates, Symposiums). | **Parallel Test:** Integration tests verify MinIO pre-signed upload/download and timetable conflict/CRUD endpoints. |
| **Day 7** | **Circulars & Academic Feed** | Build Circulars & Notice API supporting target audiences (`ALL_CAMPUS`, `DEPARTMENT`, `BATCH_SEM`, `PLACEMENT_CELL`) and PDF attachments. | Build Rich-Text Circular Publisher and **Course Assignments / Academic Updates** Web UI for Faculty. | **Week 1 Test Gate:** Backend + Next.js test suites pass; E2E check verifies circular publishing & assignment creation. |

---

### 🗓️ Week 2 (Days 8–14): Attendance, Leave/OD, College Fees, Exams, Library & Grievance

| Day | Focus Area | Morning (AM) Coding Tasks | Afternoon / Evening (PM) Coding Tasks | Parallel Testing & Just-in-Time Deliverable |
| :--- | :--- | :--- | :--- | :--- |
| **Day 8** | **Period Attendance Engine** | Design `attendance_sessions` & `attendance_records` tables (`course_id`, `period_no`, `date`, `status`: `PRESENT`/`ABSENT`/`OD`/`LEAVE`). Build batch submit API (`POST /attendance/mark`). | Build Faculty 1-Click Period Attendance Web Grid (default `PRESENT`, single click toggles `ABSENT`). Build live **Subject-wise % & 75% Shortage Calculator** service. | **Parallel Test:** Unit & API tests verify 60-student marking latency and exact 75% threshold calculations (`Safe` / `Warning` / `Danger`). |
| **Day 9** | **Parent Leave & OD Workflow** | Build `leave_od_requests` schema (`type`: `MEDICAL_LEAVE` / `PERSONAL_LEAVE` / `ON_DUTY`, `from_date`, `to_date`, `proof_url`, `approval_stage`: `PENDING_MENTOR` / `PENDING_HOD` / `APPROVED` / `REJECTED`). | Build Mentor & HOD Approval Inbox Web UI with proof image/PDF viewer. Implement **Auto-Sync**: approved Leave/OD automatically updates matching period attendance rosters. | **Parallel Test:** End-to-end API + Playwright test verifies Mentor $\rightarrow$ HOD approval chain and automatic attendance `OD`/`ON_LEAVE` sync. |
| **Day 10** | **College Fee & Concession Engine** | Build `fee_structures`, `student_fee_invoices`, and `scholarships` tables covering **Semester Tuition, Hostel/Mess, and Exam/Arrear** fee heads. | Build Accounts Web UI to configure semester fee structures, apply First-Graduate/Merit scholarships, and generate student fee invoices in batch. | **Parallel Test:** Integration tests verify invoice math, scholarship deductions, and decimal precision across fee heads. |
| **Day 11** | **Razorpay UPI & PDF Receipts** | Integrate Razorpay Orders API (`POST /fees/create-order`) using **Sandbox keys** with strict `idempotency_key` guarding against duplicate charges. | Implement `POST /webhooks/razorpay` with HMAC SHA-256 signature verification. Build OpenPDF/FlyingSaucer generator creating branded College Fee Receipt PDFs uploaded to MinIO/S3. | **Parallel Test:** Mocked webhook & concurrency tests verify invalid signature rejection, idempotent replay safety, and atomic `PAID` transition. |
| **Day 12** | **CIA, Sem Exams & CGPA** | Build `exam_sessions`, `exam_marks`, and `student_cgpa_summary` tables. Build Apache POI Excel bulk marks importer for **CIA 1, CIA 2, Model, Lab, and End-Semester** exams. | Implement credit-weighted **GPA / CGPA & Arrear Backlog** calculation engine + **Controller of Examinations (CoE)** "Verify & Publish" workflow gate on Web Portal. | **Parallel Test:** Unit & integration tests verify `DRAFT` visibility lock, CoE publish transition, GPA/CGPA rounding, and arrear flagging. |
| **Day 13** | **Grade Sheets & FCM Push** | Build dynamic **Semester Grade Sheet PDF Generator** (College header, credits, grade points, GPA/CGPA, CoE signature stamp). | Integrate **Firebase Admin SDK** + async notification worker dispatching FCM alerts for **Period Bunk/Absent**, **< 75% Shortage**, **Leave/OD Status**, **Fee Due**, and **Result Published**. | **Parallel Test + JIT Non-Code:** Create **Firebase Project** today for live FCM credentials; run integration tests verifying async dispatch `< 2s` on absent mark. |
| **Day 14** | **Library & Grievance Desk API** | Build `library_loans` and `grievance_tickets` schema + Admin/Staff ticket resolution & library record Web UIs. | Build REST APIs for borrowed library books/fines, Mentor/HOD contact directory, and parent feedback ticket submission & tracking. | **Week 2 Gate + JIT Non-Code:** Full backend & Web test suites pass. Submit **Razorpay/Cashfree Live KYC** and **TRAI DLT/SMS** registration now so approvals land before Day 20. |

---

### 🗓️ Week 3 (Days 15–20): Flutter Parent Mobile App, Parallel Mobile QA & Launch

| Day | Focus Area | Morning (AM) Coding Tasks | Afternoon / Evening (PM) Coding Tasks | Parallel Testing & Just-in-Time Deliverable |
| :--- | :--- | :--- | :--- | :--- |
| **Day 15** | **Flutter Core & Auth UI** | Initialize Flutter 3.x project with Clean Architecture (`core/`, `features/`), Riverpod/BLoC, Dio HTTP client (JWT auto-refresh interceptor), and Material 3 Design Tokens + Lucide/Phosphor SVGs. | Build **Splash**, **Onboarding**, **Parent Mobile OTP Login**, **Biometric Lock** (`local_auth`), and **Restricted Access** gate screen. | **Parallel Test:** Flutter widget tests + Dio interceptor unit tests verify OTP flow, token refresh, and biometric/restricted state routing. |
| **Day 16** | **Parent Home & Ward Switcher** | Build **1-Tap Ward/Sibling Switcher** top app bar pill (reloads all providers for selected child) and **Ward Profile Screen** (RegNo, Dept, Sem, Batch, Mentor photo). | Build **Smart Parent Home Dashboard** (Today's Hour-by-Hour status strip, Overall Attendance Gauge, 75% Alert banner, Quick Action pills) + **Timetable & Academic Calendar** screens. | **Parallel Test:** Provider/BLoC state tests + widget tests verify ward switching resets and refreshes all dashboard data cleanly. |
| **Day 17** | **75% Monitor & Leave/OD UI** | Build **Subject-Wise Attendance Screen** showing per-course %, attended/total hours, and *"Attend next X classes to reach 75%"* indicator + monthly calendar view. | Build **Apply Leave / On-Duty (OD) Bottom Sheet** (Type selector, From-To dates, Reason, Camera/Gallery proof upload) + **Leave History & Live Mentor/HOD Status** tracker. | **Parallel Test + JIT Non-Code:** Widget/integration tests cover Leave/OD form validation & proof upload. Provision **Staging Cloud Infra** (Postgres 16, Redis, S3/R2, VM, Vercel) as needed for staging tests. |
| **Day 18** | **Circulars, Marks & PDF Viewer** | Build **Circulars & Placement/Exam Feed** (filterable by Campus, Dept, Placement) and **Course Assignments / Central Library** screens. | Build **CIA Internal Marks, GPA/CGPA & Arrear Tracker Screen** + **In-App PDF Viewer** (`flutter_pdfview` + Share/Download) for Semester Grade Sheets and Circulars. | **Parallel Test + JIT Non-Code:** Widget tests verify marks/arrear rendering and PDF view states. Prepare **Play Console / Apple Developer** accounts if targeting store distribution. |
| **Day 19** | **Fee Hub, Grievance & Offline** | Build **College Fee Hub** (Semester/Hostel/Exam/Arrear breakdown) + **Razorpay Flutter SDK** UPI checkout + Instant PDF Receipt view. Build **Mentor/HOD Directory & Grievance Feedback** screens. | Wire **FCM** foreground/background handlers with deep-linking (tapping Bunk Alert opens Attendance screen). Configure **Drift/SQLite** offline cache for Timetable, Circulars & Profile. | **Parallel Test + JIT Non-Code:** Fetch **Sentry DSNs** right before wiring telemetry; verify offline Airplane Mode SQLite cache & FCM deep-link tests. |
| **Day 20** | **Final Regression, Load Test & Go-Live** | Run full cross-platform **Golden Path Regression Suite** (Web + API + Mobile) and execute **k6 Load Test** (5,000 concurrent morning attendance/login requests, `< 200ms` p95). | Swap in approved **Live Payment/DLT keys**, deploy Backend + Postgres + Redis on Cloud, deploy Next.js Web on Vercel, and build signed Android Release APK (`flutter build apk --release --split-per-abi`). | **Go-Live:** Production Web URL, Live API, and verified `< 15 MB` signed `app-release.apk` handed over for pilot launch. |

---

## 6. Go-Live Acceptance Checklist (Day 20 Gate)

- [ ] **Continuous Test Suites Green:** Backend unit/Testcontainers suite, Next.js Playwright E2E suite, and Flutter unit/widget/offline tests all pass in CI/local runs.
- [ ] **Multi-Tenancy Verified:** College A admin/parent cannot access any College B data via modified JWT or `X-College-ID` headers.
- [ ] **Period Attendance + Bunk Alert:** Faculty marks Hour 2 absent $\rightarrow$ Parent receives FCM alert in `< 3` seconds.
- [ ] **Leave/OD Auto-Sync:** Parent submits Leave/OD $\rightarrow$ Mentor/HOD approves on Web $\rightarrow$ Attendance updates automatically.
- [ ] **ACID Fee Settlement:** Razorpay webhook validates signature, marks invoice `PAID`, prevents double payments, and generates S3 PDF receipt.
- [ ] **Exam & CGPA Accuracy:** CoE publishes marks $\rightarrow$ Credit-weighted GPA/CGPA & Arrear count match university rules $\rightarrow$ PDF Grade Sheet renders cleanly.
- [ ] **Load & App Footprint:** k6 load test meets 5,000-concurrent target (`< 200ms` p95); signed Android APK installs cleanly (`< 15 MB` per ABI split) and renders cached Timetable/Profile with Airplane Mode ON.
