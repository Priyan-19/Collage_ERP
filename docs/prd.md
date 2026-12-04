# 📘 Product Requirements Document (PRD): College ERP & Parent Ecosystem

> **Document Status**: Master V1.0 Specification  
> **Domain**: Higher Education / Colleges & Universities (Engineering, Arts & Science, Polytechnic, Nursing)  
> **Primary Mobile Persona**: **Parent / Guardian** (with complete academic, attendance, and financial oversight over their ward)  
> **Web Portal Personas**: College Admin, Principal/Dean, Controller of Examinations (CoE), HOD, Faculty/Mentor, Accounts Officer  

---

## 1. Product Vision & Problem Statement

### 1.1 Background
Existing campus portals (modeled on legacy school apps like `com.nskparent`) lack college-specific academic workflows and force parents to rely on phone calls or word-of-mouth from their children. Parents of college students frequently discover attendance shortages (< 75%), internal assessment failures, or pending arrears only at the end of the semester when exam hall tickets are blocked.

### 1.2 Solution
A **Two-Sided, Multi-Tenant College ERP Ecosystem**:
1. **Side 1 — College Web Portal (Next.js 15)**: High-speed operational command center for Administration, Faculty, Mentors, HODs, CoE, and Accounts teams.
2. **Side 2 — Parent Mobile App (Flutter Android/iOS)**: Parent-first mobile companion offering real-time hour-by-hour attendance & bunk alerts, parent-initiated Leave/On-Duty (OD) approvals, transparent CIA/GPA & arrear tracking, and 1-click UPI college fee payments.

---

## 2. User Personas & Role-Based Access Control (RBAC)

| Role ID | Persona | Platform | Core Permissions & Capabilities |
| :--- | :--- | :--- | :--- |
| `SUPER_ADMIN` | SaaS Platform Owner | Web | Onboard new colleges, manage tenant subscriptions, global system health. |
| `COLLEGE_ADMIN` | Principal / Dean / Admin | Web | Configure campus branding, degrees, departments, batches, semesters, bulk imports, publish campus-wide circulars. |
| `COE` | Controller of Examinations | Web | Schedule CIA/Semester exams, verify bulk marks uploads, lock & publish results, generate official Grade Sheets. |
| `HOD` | Head of Department | Web | Oversee department timetable, monitor `< 75%` attendance defaulters, 2nd-level Leave & On-Duty (OD) approval, dept circulars. |
| `FACULTY` | Professor / Class Mentor | Web | Mark hour-by-hour attendance, upload CIA marks & course assignments, 1st-level Leave/OD approval for assigned mentees. |
| `ACCOUNTS` | Finance / Scholarship Cell | Web | Configure semester/hostel/exam fee structures, apply scholarships, track online Razorpay/Cashfree settlements & defaulters. |
| `PARENT` | **Parent / Guardian (Primary)** | **Mobile App** | Login via OTP, switch between multiple wards, track hourly attendance & bunk alerts, apply Leave/OD consent, pay fees via UPI, and view CIA/GPA/Arrears & Grade PDFs. |

---

## 3. Functional Requirements & Screen Specifications

### Module 1: Multi-Tenant Auth, Security & Ward Switcher
* **FR-1.1 Multi-Tenant Isolation**: Every user, record, and API request must be strictly scoped to a `college_id`. Cross-tenant access must return `403 Forbidden` enforced via PostgreSQL Row-Level Security (RLS).
* **FR-1.2 Parent Authentication**:
  - Parent enters 10-digit registered mobile number $\rightarrow$ Receives 6-digit OTP (5-min expiry, max 3 retries in Redis).
  - Upon verification, backend issues stateless JWT (`15m` expiry) + Refresh Token (`30d` expiry).
  - Supports **Biometric Lock** (Fingerprint / Face ID) via device keystore on subsequent opens.
* **FR-1.3 Ward / Sibling Switcher**:
  - If a parent mobile number is mapped to multiple students across departments/semesters in the college group, the top app bar renders a **Ward Selector Pill**.
  - Selecting another ward refreshes all dashboard, attendance, fee, and marks providers instantaneously without re-login.
* **FR-1.4 Access Restriction Gate**:
  - Admin can flag an account (`RESTRICTED` due to disciplinary hold or long-overdue fees), rendering an informative hold screen with office contact actions.

### Module 2: College Academic Hierarchy & Timetable
* **FR-2.1 Academic Hierarchy**:
  - Structure: `College` $\rightarrow$ `Program / Degree` (e.g., B.E, B.Sc, MBA) $\rightarrow$ `Department` (e.g., CSE, ECE) $\rightarrow$ `Batch` (e.g., 2024–2028) $\rightarrow$ `Semester` (1–8) $\rightarrow$ `Section` (A, B) $\rightarrow$ `Courses` (Course Code, Name, Credits, Core/Elective).
* **FR-2.2 Bulk Excel Onboarding (Web)**:
  - Admin uploads `.xlsx` roster containing student Registration No, Roll No, Department, Batch, Semester, Parent Name, and Parent Mobile.
  - Validation checks duplicate `reg_no`, invalid phone numbers, and displays line-by-line error feedback before committing.
* **FR-2.3 Hour-by-Hour Timetable & Academic Calendar**:
  - Web UI allows HOD/Admin to configure Periods 1–8 (Mon–Sat) mapped to `course_id`, `faculty_id`, and `room_no`.
  - Mobile App displays today's live hourly schedule + full weekly grid + Academic Calendar (Holidays, CIA Dates, Semester Exam Start, Symposiums).

### Module 3: Hour-by-Hour Attendance & 75% Shortage Engine
* **FR-3.1 Period-Wise Marking (Faculty Web)**:
  - Faculty selects `Department + Semester + Section + Course + Period (1–8)` for the date.
  - Roster loads pre-checked as `PRESENT` (students with approved Leave/OD for that date are pre-locked as `ON_LEAVE` / `OD`).
  - Faculty toggles absent students in 1 click and hits **Submit Attendance**.
* **FR-3.2 Real-Time Bunk / Absent Alert (FCM Push)**:
  - Immediately upon submission, an async worker sends a targeted push notification to the parents of absent students:
    > *"Attendance Alert: [Ward Name] was marked ABSENT for Hour 3 (CS3401 - Database Systems) on 25-Nov-2026."*
* **FR-3.3 Live Subject-Wise % & 75% Calculator (Mobile)**:
  - Formula per course:
    $$\text{Attendance \%} = \frac{\text{Present Hours} + \text{Approved OD Hours}}{\text{Total Conducted Hours}} \times 100$$
  - **Actionable Status Indicator**:
    - $\ge 75\%$: Green (`Safe` — e.g. *"84% — Can miss up to X hours safely"*).
    - $65\% - 74.9\%$: Amber (`Condonation Zone` — *"71% — Must attend next Y classes continuously to reach 75%"*).
    - $< 65\%$: Red (`Detention Risk` — *"61% — Immediate Mentor meeting required"*).

### Module 4: Parent-Initiated Leave & On-Duty (OD) Workflow
*(Addresses the #1 missing capability from the legacy app architecture)*
* **FR-4.1 Leave & OD Submission (Mobile App)**:
  - Parent selects request type:
    1. `MEDICAL_LEAVE` (Sick / Hospitalization)
    2. `PERSONAL_LEAVE` (Family Function / Emergency)
    3. `ON_DUTY` (Hackathon, Inter-College Symposium, Sports, Placement Drive, Internship)
  - Inputs: `From Date`, `To Date`, `Session` (Full Day / Forenoon / Afternoon / Specific Hours), `Reason Text`, and **Proof Upload** (Medical prescription / Event invite via Camera or PDF/Image picker uploaded to S3).
* **FR-4.2 Two-Stage Approval Chain (Web Portal)**:
  - Status Lifecycle: `PENDING_MENTOR` $\rightarrow$ `PENDING_HOD` $\rightarrow$ `APPROVED` / `REJECTED`.
  - Class Mentor reviews and approves/forwards to HOD (optional config: Mentor-only approval for 1-day casual leave; HOD required for $> 2$ days or OD).
* **FR-4.3 Attendance Auto-Sync & Notification**:
  - Once `APPROVED`, the attendance engine automatically marks matching period records as `ON_LEAVE` or `OD` (OD counts positively toward the 75% attendance numerator).
  - Parent receives an instant FCM notification on approval/rejection with Mentor/HOD remarks.

### Module 5: Circulars, Course Assignments & Library
* **FR-5.1 Targeted Circulars & Placement Notices**:
  - Admin/HOD/Placement Officer publishes notices with target scope: `ALL_CAMPUS`, `SPECIFIC_DEPARTMENT`, `SPECIFIC_BATCH_SEM`, or `PLACEMENT_ELIGIBLE`.
  - Supports rich text + S3 PDF/Image attachments.
  - Parent App renders unread badge counters and opens PDFs natively using `flutter_pdfview`.
* **FR-5.2 Assignments & Lab Records**:
  - Faculty posts subject assignments with due dates and reference PDFs. Parents view submission status (`Pending` / `Submitted` / `Late`).
* **FR-5.3 Central Library Tracker**:
  - Displays currently borrowed books, issue date, return due date, and accrued library fine amount.

### Module 6: Examinations, CIA Marks, GPA/CGPA & Arrear Tracker
* **FR-6.1 Marks Entry & CoE Publishing Gate (Web)**:
  - Supports **Internal Assessments** (`CIA 1`, `CIA 2`, `Model Exam`, `Lab`, `Assignment`) and **End-Semester University Exams**.
  - Faculty uploads marks via Excel template or AG Grid Web Editor.
  - Marks remain in `DRAFT` until **Controller of Examinations (CoE)** clicks **Verify & Publish**.
* **FR-6.2 Credit-Weighted GPA / CGPA & Arrear Engine**:
  - Semester GPA formula:
    $$\text{GPA} = \frac{\sum (\text{Course Credits} \times \text{Grade Point})}{\sum \text{Total Semester Credits}}$$
  - Automatically flags courses with grade `RA` / `U` / `F` into an **Active Arrears List** visible clearly to Parents.
* **FR-6.3 Dynamic PDF Grade Sheet**:
  - Upon CoE publication, system generates a branded PDF Grade Sheet (College crest, Student RegNo, Course-wise marks/grades, GPA, CGPA, CoE seal) stored on S3 and viewable/downloadable in Mobile App.

### Module 7: FinTech College Fee Hub & Payments
* **FR-7.1 College Fee Heads & Concessions**:
  - Supports granular fee heads: `SEMESTER_TUITION`, `HOSTEL_MESS`, `EXAM_FEE`, `ARREAR_FEE`, `LAB_CAUTION`.
  - Accounts team configures student-level **Scholarships / First-Graduate Concessions** and automated late-fee rules.
* **FR-7.2 Razorpay / Cashfree UPI Payment Flow**:
  - Parent views itemized dues (`Total Payable`) and taps **Pay Now**.
  - Backend generates an idempotent order (`idempotency_key` prevents double charges) and opens **Razorpay / Cashfree Native SDK** (UPI Intent: GPay, PhonePe, Paytm, Cards, NetBanking).
* **FR-7.3 Idempotent Webhook & PDF Receipt**:
  - Backend verifies HMAC SHA-256 webhook signature (`payment.captured`), atomically updates invoice status to `PAID` inside a `@Transactional` DB block, generates a GST/College-compliant PDF receipt on S3, and pushes confirmation notification.

### Module 8: Mentor Directory & Parent Grievance Desk
* **FR-8.1 Mentor & HOD Contact Card**: Displays assigned Class Mentor and HOD name, department office extension, official email, and consultation hours.
* **FR-8.2 Parent Feedback / Grievance Ticket**: Parent submits categorized tickets (`Academic`, `Hostel`, `Fee Discrepancy`, `Other`) tracked until Admin resolution.

---

## 4. Multi-Tenant PostgreSQL 16 Database Schema

All core tables include `college_id UUID NOT NULL` with PostgreSQL Row-Level Security (RLS) enforced.

```mermaid
erDiagram
    COLLEGES ||--o{ DEPARTMENTS : has
    COLLEGES ||--o{ PROGRAMS : offers
    PROGRAMS ||--o{ BATCHES : contains
    DEPARTMENTS ||--o{ STUDENTS : enrolls
    DEPARTMENTS ||--o{ FACULTY : employs
    BATCHES ||--o{ SEMESTERS : has
    SEMESTERS ||--o{ COURSES : includes
    PARENTS ||--o{ STUDENT_PARENT_MAP : linked_to
    STUDENTS ||--o{ STUDENT_PARENT_MAP : belongs_to
    STUDENTS ||--o{ ATTENDANCE_RECORDS : has
    COURSES ||--o{ ATTENDANCE_RECORDS : tracked_in
    STUDENTS ||--o{ LEAVE_OD_REQUESTS : submits
    STUDENTS ||--o{ FEE_INVOICES : billed
    FEE_INVOICES ||--o{ FEE_TRANSACTIONS : paid_via
    STUDENTS ||--o{ EXAM_MARKS : scores
    COURSES ||--o{ EXAM_MARKS : evaluated_in
```

### Core DDL Summary (PostgreSQL 16)
```sql
-- 1. Multi-Tenant Root
CREATE TABLE colleges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(20) UNIQUE NOT NULL,
    name VARCHAR(255) NOT NULL,
    logo_url TEXT,
    primary_color VARCHAR(10) DEFAULT '#1E3A8A',
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 2. Academic Structure
CREATE TABLE departments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    code VARCHAR(20) NOT NULL, -- e.g., CSE, ECE
    name VARCHAR(150) NOT NULL,
    hod_user_id UUID
);

CREATE TABLE batches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    program_name VARCHAR(50) NOT NULL, -- B.E, B.Sc, MBA
    start_year INT NOT NULL,
    end_year INT NOT NULL,
    current_semester INT NOT NULL DEFAULT 1
);

CREATE TABLE courses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    department_id UUID NOT NULL REFERENCES departments(id),
    semester_number INT NOT NULL,
    course_code VARCHAR(20) NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    credits DECIMAL(3,1) NOT NULL,
    course_type VARCHAR(20) DEFAULT 'CORE' -- CORE, LAB, ELECTIVE
);

-- 3. Identities (Parent-First Linkage)
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    role VARCHAR(30) NOT NULL, -- COLLEGE_ADMIN, COE, HOD, FACULTY, ACCOUNTS, PARENT
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(150),
    password_hash TEXT,
    fcm_token TEXT,
    is_active BOOLEAN DEFAULT TRUE
);

CREATE TABLE students (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    reg_no VARCHAR(50) NOT NULL,
    roll_no VARCHAR(50),
    full_name VARCHAR(150) NOT NULL,
    department_id UUID NOT NULL REFERENCES departments(id),
    batch_id UUID NOT NULL REFERENCES batches(id),
    section VARCHAR(10) NOT NULL,
    mentor_user_id UUID REFERENCES users(id),
    access_status VARCHAR(20) DEFAULT 'ACTIVE', -- ACTIVE, RESTRICTED
    UNIQUE (college_id, reg_no)
);

CREATE TABLE student_parent_map (
    parent_user_id UUID NOT NULL REFERENCES users(id),
    student_id UUID NOT NULL REFERENCES students(id),
    relationship VARCHAR(30) DEFAULT 'GUARDIAN',
    PRIMARY KEY (parent_user_id, student_id)
);

-- 4. Hour-by-Hour Attendance
CREATE TABLE attendance_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    student_id UUID NOT NULL REFERENCES students(id),
    course_id UUID NOT NULL REFERENCES courses(id),
    attendance_date DATE NOT NULL,
    period_number INT NOT NULL CHECK (period_number BETWEEN 1 AND 10),
    status VARCHAR(15) NOT NULL, -- PRESENT, ABSENT, OD, ON_LEAVE
    marked_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (student_id, attendance_date, period_number)
);
CREATE INDEX idx_att_student_course ON attendance_records(college_id, student_id, course_id);

-- 5. Leave & On-Duty (OD)
CREATE TABLE leave_od_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    student_id UUID NOT NULL REFERENCES students(id),
    requested_by_parent_id UUID NOT NULL REFERENCES users(id),
    request_type VARCHAR(20) NOT NULL, -- MEDICAL_LEAVE, PERSONAL_LEAVE, ON_DUTY
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    reason TEXT NOT NULL,
    proof_url TEXT,
    status VARCHAR(25) DEFAULT 'PENDING_MENTOR', -- PENDING_MENTOR, PENDING_HOD, APPROVED, REJECTED
    mentor_remarks TEXT,
    hod_remarks TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 6. Examinations & GPA/CGPA
CREATE TABLE exam_marks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    student_id UUID NOT NULL REFERENCES students(id),
    course_id UUID NOT NULL REFERENCES courses(id),
    semester_number INT NOT NULL,
    exam_type VARCHAR(20) NOT NULL, -- CIA1, CIA2, MODEL, SEMESTER
    marks_obtained DECIMAL(5,2),
    max_marks DECIMAL(5,2) NOT NULL,
    grade VARCHAR(5), -- O, A+, A, B+, B, RA
    is_arrear BOOLEAN DEFAULT FALSE,
    publish_status VARCHAR(20) DEFAULT 'DRAFT', -- DRAFT, PUBLISHED
    UNIQUE (student_id, course_id, semester_number, exam_type)
);

-- 7. FinTech Fee Ledger
CREATE TABLE fee_invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    student_id UUID NOT NULL REFERENCES students(id),
    semester_number INT NOT NULL,
    fee_category VARCHAR(30) NOT NULL, -- TUITION, HOSTEL, EXAM, ARREAR
    gross_amount DECIMAL(10,2) NOT NULL,
    scholarship_discount DECIMAL(10,2) DEFAULT 0.00,
    net_payable DECIMAL(10,2) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(20) DEFAULT 'UNPAID' -- UNPAID, PAID, PARTIAL
);

CREATE TABLE fee_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id UUID NOT NULL REFERENCES colleges(id),
    invoice_id UUID NOT NULL REFERENCES fee_invoices(id),
    gateway_name VARCHAR(20) NOT NULL, -- RAZORPAY, CASHFREE
    gateway_order_id VARCHAR(100) UNIQUE NOT NULL,
    gateway_payment_id VARCHAR(100) UNIQUE,
    idempotency_key VARCHAR(100) UNIQUE NOT NULL,
    amount_paid DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL, -- INITIATED, SUCCESS, FAILED
    receipt_pdf_url TEXT,
    paid_at TIMESTAMPTZ
);
```

---

## 5. Core API Contract Specification (REST v1)

All authenticated requests carry `Authorization: Bearer <JWT>` and `X-College-ID: <UUID>`.

| Domain | Method & Endpoint | Caller | Description |
| :--- | :--- | :--- | :--- |
| **Auth** | `POST /api/v1/auth/otp/send` | Parent | Sends 6-digit OTP to registered phone number (Redis TTL 5m). |
| **Auth** | `POST /api/v1/auth/otp/verify` | Parent | Verifies OTP; returns JWT, Refresh Token, and mapped wards list. |
| **Parent** | `GET /api/v1/parent/wards/{studentId}/dashboard` | Parent | Returns today's hourly status, overall %, 75% warnings, recent notices, fee due total. |
| **Attendance** | `POST /api/v1/faculty/attendance/mark` | Faculty | Marks period attendance in batch; dispatches FCM bunk alerts to absent wards' parents. |
| **Attendance** | `GET /api/v1/parent/wards/{studentId}/attendance` | Parent | Returns subject-wise % breakdown, "classes needed for 75%", and monthly calendar grid. |
| **Leave/OD** | `POST /api/v1/parent/wards/{studentId}/leaves` | Parent | Submits Leave/OD request with optional S3 proof URL. |
| **Leave/OD** | `POST /api/v1/staff/leaves/{requestId}/action` | Mentor/HOD | Approves/Rejects Leave/OD; triggers attendance roster auto-sync if approved. |
| **Exams** | `POST /api/v1/faculty/marks/bulk-import` | Faculty | Parses Excel marksheet (`CIA1`, `CIA2`, `SEMESTER`) into `DRAFT`. |
| **Exams** | `POST /api/v1/coe/exams/{semId}/publish` | CoE | Locks marks, computes GPA/CGPA & arrears, generates S3 PDF Grade Sheets, sends FCM alert. |
| **Exams** | `GET /api/v1/parent/wards/{studentId}/results` | Parent | Returns CIA marks, semester GPA/CGPA, active arrears, and Grade Sheet PDF URL. |
| **Fees** | `GET /api/v1/parent/wards/{studentId}/fees` | Parent | Lists unpaid & paid invoices (Tuition, Hostel, Exam, Arrear) with concession details. |
| **Fees** | `POST /api/v1/parent/fees/create-order` | Parent | Generates idempotent Razorpay/Cashfree payment order ID. |
| **Fees** | `POST /api/v1/webhooks/razorpay` | Gateway | Verifies SHA-256 signature, marks invoice `PAID`, generates S3 PDF receipt. |

---

## 6. Mobile App UI/UX & Navigation Architecture (Flutter)

### 6.1 Navigation Shell
* **Persistent Top Header**:
  - Left: **Ward Switcher Pill** (`[Avatar] Karthik R. • CSE III ▼`) for 1-tap child switching.
  - Right: **Notification Bell** with unread dot + **Emergency SOS/Contact**.
* **4-Tab Bottom Navigation Bar**:
  1. **Home** (`Dashboard`): Today's Hour-by-Hour status strip, Overall Attendance Gauge, `< 75%` Alert card, Quick Shortcuts (`Apply Leave/OD`, `Pay Fees`, `Timetable`, `Grade Sheets`), Latest Circulars.
  2. **Academics**: Sub-tabs for `Attendance (Subject % + Calendar)`, `Leave / OD`, `Timetable`, `CIA & CGPA / Arrears`, `Assignments & Library`.
  3. **Fees**: Pending Invoices card, Razorpay 1-Click UPI Checkout, Past Payment History & Instant PDF Receipts.
  4. **Campus & More**: `Academic Calendar`, `Circulars Archive`, `Mentor & HOD Contact`, `Feedback Desk`, `Student Profile`.

### 6.2 Design System Requirements
* **Visual Language**: Clean Material 3 + crisp elevation cards, color-coded semantic badges (`#16A34A` Safe $\ge 75\%$, `#D97706` Warning $65–74\%$, `#DC2626` Danger $< 65\%$).
* **Asset Optimization**: Use **Lucide / Phosphor SVG icons** (`flutter_svg`) and a single unified variable font (**Plus Jakarta Sans** or **Inter**) to keep release APK splits `< 15 MB` (fixing the 27MB PNG/5-font bloat of the reference APK).

---

## 7. Non-Functional Requirements (NFRs)

| Category | Requirement & Target Metric |
| :--- | :--- |
| **Performance & Concurrency** | Support **5,000+ concurrent requests** during morning attendance/login spikes (8:30–9:30 AM) with `< 200ms` p95 API response time via Java 21 Virtual Threads + PgBouncer. |
| **Reliability & ACID** | **Zero duplicate fee charges** or lost transactions via `idempotency_key`, PostgreSQL `@Transactional` locks, and webhook signature verification. |
| **Multi-Tenant Security** | Strict `college_id` isolation via PostgreSQL RLS + JWT claim verification; encrypted device token storage (Android Keystore / iOS Keychain). |
| **Offline Resilience** | Flutter **Drift / SQLite** caches Timetable, Student Profile, Attendance Summary, and downloaded PDFs so parents can view critical data without internet. |
| **Observability** | Structured JSON logging, Sentry crash reporting (Mobile + Web + Backend), and health checks (`/actuator/health`). |

---

## 8. Acceptance & Release Definition of Done

1. **Continuous Parallel Testing:** Automated tests are authored and verified alongside every module during development (Flyway/RLS isolation tests, Spring Boot unit & Testcontainers/`MockMvc` integration tests, Next.js type-checks & Playwright E2E flows, and Flutter unit/widget/offline tests).
2. **Database & Migrations:** Complete PostgreSQL schema + Flyway migrations passing with zero warnings and verified RLS policies.
3. **Backend API Verification:** Spring Boot API suite passes integration tests covering Multi-Tenant isolation, Period Attendance $\rightarrow$ FCM Alert, Leave/OD Auto-Sync, GPA calculation, and Razorpay Webhook settlement.
4. **Web & Mobile Release Readiness:** Next.js College Admin & Faculty Web Portal deployed on Vercel/Cloudflare with all role-specific views functional, and Flutter Parent App compiled as signed Android Release APK (`app-release.apk`, `< 15 MB` per ABI split) verified on physical Android hardware across all core user journeys.
5. **Just-in-Time External Gates:** Required live third-party services (Razorpay/Cashfree Live KYC, DLT/FCM credentials, Cloud infra, Maps/Sentry keys) provisioned at their integration milestones and verified prior to final production cutover.
