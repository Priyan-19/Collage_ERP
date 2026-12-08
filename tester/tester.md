# EduLedger & RollCall — QA Tester Guide

---

## 1. Project Overview

### Architecture & Tech Stack
- **Backend (`backend/`):** Spring Boot 3.3.6 (Java 21), Spring Security (stateless JWT + refresh rotation), Flyway (`V1__init_schema.sql`), Spring Data JPA + `JdbcTemplate`, PostgreSQL 16 (Row-Level Security tenant isolation via `app.current_college_id`), Redis 7 (OTP & caching), and MinIO/Silo S3-compatible storage.
- **Web Portal (`web/` — EduLedger):** Next.js 15.0.3 (App Router), React 18.3.1, TypeScript, Tailwind CSS 3.4, Zustand.
- **Mobile App (`mobile/` — RollCall):** Flutter 3.x (Dart), Riverpod, Dio (JWT auto-refresh interceptor), `flutter_secure_storage`, `local_auth` biometric lock, offline JSON snapshot cache.
- **Infrastructure (`infra/`, `docker-compose.yml`):** Dockerized PostgreSQL 16 (`:5433`), Redis 7 (`:6380`), MinIO/Silo (`:9000` API / `:9001` Console), Nginx config, and k6 load test script.

### Key Modifications & Features Implemented
1. **Multi-Tenancy & Auth:**
   - Row-Level Security (`tenant_isolation_policy`) across all tenant tables.
   - Separate College Login (`/login` via College Code or subdomain auto-detection) and Super Admin Login (`/superadmin/login`).
   - Tenant ID display is restricted strictly to the Super Admin dashboard (`/super-admin/colleges`).
   - Automatic `departments.hod_user_id` synchronization when creating, updating, or deleting `HOD` users in `StaffService`.
2. **EduLedger Web Portal Modules:**
   - **Super Admin:** Tenant college onboarding, brand color/logo display, and cross-tenant statistics (`get_college_stats`).
   - **College Admin:** Campus Branding, Degree Programs, Departments, Batches & Semesters, Courses & Elective Allocations, Faculty & Staff RBAC Directory, Student Registry (manual + bulk CSV/Excel import), Timetable Builder (with faculty double-booking conflict detection), Academic Calendar, and Circulars (with S3 PDF attachments).
   - **HOD & Faculty:** Department & Teaching Workspaces, Course Assignments, Period Attendance Marking + 75% Shortage Monitor, Mentor $\rightarrow$ HOD Leave/OD Approval Inbox, and Exam Marks Entry/Excel Import.
   - **COE & Accounts:** Exam Session Verification/Publishing + Grade Sheet PDF Export (`/coe/exams`), Fee Structures, Scholarships (`FIXED` / `PERCENTAGE`), and Batch Student Fee Invoice Generation (`/accounts/fees`).
   - **UI/UX:** Sharp `0px` Swiss/Editorial design system (`#0B2B26` $\rightarrow$ `#0F766E` gradient, `#F6F6F2` canvas, `Plus Jakarta Sans`), mobile-responsive drawer/modals/tables, and **EduLedger** branding + transparent `logo.png`.
3. **RollCall Parent Mobile App:**
   - Animated opening splash screen + Pine-to-Teal Parent OTP Login (`10.0.2.2:8080`).
   - 1-Tap Ward/Sibling Switcher, Smart Home Dashboard (overall attendance, `<75%` alert, pending fees, today's period status), Subject-Wise 75% Monitor, Apply Leave/OD bottom sheet & approval tracker, Marks & CGPA summary, Weekly Timetable & Calendar, Circulars, Assignments, Fee Invoices, Library Loans, Mentor/HOD Directory, Grievance Tickets, and offline snapshot fallback.
4. **Feature On Hold:**
   - **Day 11 (Razorpay UPI Checkout & Fee Receipt PDFs)** is intentionally on hold and excluded from active payment flows.

---

## 2. Manual Setup and Testing Instructions

### Prerequisites
- **Docker Desktop**
- **Java 21 (JDK 21)** & **Apache Maven 3.9+**
- **Node.js 20+** & **npm**
- **Flutter SDK 3.x** & **Android Studio** (with an Android Virtual Device, e.g., Pixel 8) for mobile testing

### Environment Configuration
1. From the repository root, create `.env` from `.env.example` (if not already present):
   ```powershell
   Copy-Item .env.example .env
   ```
   *(Ensure `POSTGRES_DB=college_erp`, `POSTGRES_PORT=5433`, `REDIS_PORT=6380`, `MINIO_API_PORT=9000`, `MINIO_CONSOLE_PORT=9001` are set with valid local passwords matching `docker-compose.yml` defaults if unchanged.)*

### Start Required Services
1. **Start Docker Infrastructure (`erp_postgres`, `erp_redis`, `erp_minio`):**
   ```powershell
   docker compose up -d
   docker ps
   ```
   Wait until all three containers report `(healthy)`.

2. **Start Backend API (`http://localhost:8080`):**
   ```powershell
   cd backend
   mvn spring-boot:run
   ```
   Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

3. **Start EduLedger Web Portal (`http://localhost:3000`):**
   ```powershell
   cd web
   npm install
   npm run dev
   ```

4. **Start RollCall Mobile App (Android Emulator):**
   - Open `mobile/` in **Android Studio**, boot your Android Virtual Device in **Device Manager**, select it in the top device dropdown, and click **Run (▶)** (or run `cd mobile; flutter devices; flutter run -d <emulator-id>`).

---

## 3. Test Seed Data

An isolated, deterministic test dataset is provided in **`tester/seed_test_data.sql`**.
- **Isolation Guarantee:** All test rows live under dedicated College Code **`TEST99`** (`college_id = 99990000-0000-4000-8000-000000000001`), completely separate from any real/production institutions.

### Load the Test Seed Data
```powershell
docker cp "tester\seed_test_data.sql" erp_postgres:/tmp/seed_test_data.sql
docker exec -i erp_postgres psql -U erp_admin -d college_erp -v ON_ERROR_STOP=1 -f /tmp/seed_test_data.sql
```

### Seeded Test Credentials & Coverage
**College Code for all staff & parent logins:** `TEST99`  
**Password for all seeded staff accounts:** `SuperAdmin@123`

| Role | Email / Phone | What to Verify |
| :--- | :--- | :--- |
| **Platform SuperAdmin** *(built-in)* | `owner@erp.local` / `SuperAdmin@123` on `/superadmin/login` | View `TEST99` card, Tenant ID, and `View Stats`. |
| **College Admin** | `admin@test99.edu.in` on `/login` | Programs (`B.E`), Depts (`CSE`, `ECE`), Batch (`2026-2030`), Courses, Students (`3`), Timetable, Calendar, Circulars. |
| **HOD (CSE)** | `hod.cse@test99.edu.in` on `/login` | `/hod/workspace`, Leave/OD inbox, Attendance, Assignments. |
| **Faculty** | `faculty@test99.edu.in` on `/login` | `/faculty/workspace`, Period Attendance (verify `TEST26CS001` shows `50%` `<75%` alert), Assignments, Marks. |
| **COE** | `coe@test99.edu.in` on `/login` | `/coe/exams` published session (`END_SEM`) & Grade Sheet PDF download. |
| **Accounts** | `accounts@test99.edu.in` on `/login` | `/accounts/fees` (`₹50,000` fee, `₹10,000` scholarship for `TEST26CS001`, `₹40,000` net invoice). |
| **Parent (Mobile App)** | Phone `9999000101` (College Code `TEST99`) on RollCall | Read dev OTP from `mvn spring-boot:run` logs. Test 1-Tap Ward Switcher (`TEST26CS001` & `TEST26CS002`), `<75%` alert, Timetable, Marks (`CGPA 9.00`), Invoices (`₹40,000`), Library Loan, and Grievance Ticket. |

### Verify Seeded Data in PostgreSQL
```powershell
docker exec -i erp_postgres psql -U erp_admin -d college_erp -c "SELECT (SELECT COUNT(*) FROM colleges WHERE code='TEST99') AS test_colleges, (SELECT COUNT(*) FROM users WHERE college_id='99990000-0000-4000-8000-000000000001') AS test_users, (SELECT COUNT(*) FROM students WHERE college_id='99990000-0000-4000-8000-000000000001') AS test_students;"
```

---

## 4. Seed Data Cleanup

After testing, run **`tester/cleanup_test_data.sql`**. This deletes **only** the `TEST99` test tenant (`99990000-0000-4000-8000-000000000001`), cascading through its test users, students, attendance, marks, invoices, library loans, and grievances while leaving all other institutions and the `SUPER_ADMIN` account untouched.

```powershell
docker cp "tester\cleanup_test_data.sql" erp_postgres:/tmp/cleanup_test_data.sql
docker exec -i erp_postgres psql -U erp_admin -d college_erp -v ON_ERROR_STOP=1 -f /tmp/cleanup_test_data.sql
```

### Verify Cleanup
```powershell
docker exec -i erp_postgres psql -U erp_admin -d college_erp -c "SELECT (SELECT COUNT(*) FROM colleges WHERE code='TEST99') AS test_colleges_left, (SELECT COUNT(*) FROM users WHERE role='SUPER_ADMIN') AS super_admins;"
```
Expected result: `test_colleges_left = 0`, `super_admins = 1`.

---

## 5. Automated Testing Guide

### 1. Backend Unit & Integration Tests (JUnit 5 + Testcontainers)
Uses isolated ephemeral PostgreSQL 16 & Redis 7 Docker containers (does not alter your local `college_erp` database):
```powershell
mvn test -f backend/pom.xml
```
Covers multi-tenant RLS, auth/RBAC, academic hierarchy, bulk CSV/Excel student import, timetable/calendar/S3, period attendance & 75% shortage, Leave/OD workflow, fees/scholarships, exams/CGPA/grade sheets, notifications, and library/grievances.

### 2. Frontend TypeScript & Production Build Checks
```powershell
npx --prefix web tsc -p web/tsconfig.json --noEmit
npm --prefix web run build
```

### 3. Flutter Mobile Widget & Unit Tests
```powershell
cd mobile
flutter pub get
flutter test
```
Covers app boot, offline cache persistence, 1-tap ward switching, `<75%` attendance alert rendering, error retry state, and fee invoice breakdown.

### 4. PostgreSQL Row-Level Security (RLS) Isolation Test
```powershell
docker cp "infra\postgres\tests\test_rls_isolation.sql" erp_postgres:/tmp/test_rls_isolation.sql
docker exec -i erp_postgres psql -U erp_admin -d college_erp -f /tmp/test_rls_isolation.sql
```

### 5. Load Testing (k6 — Optional)
With Docker + Backend running, execute the morning attendance/login spike test (`infra/k6/morning-spike-load.js`):
```powershell
k6 run infra/k6/morning-spike-load.js
```
