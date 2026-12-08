# Leave Scheduler (Eclipse Java Command-Line Project)

Intranet-based Leave Scheduler supporting both **Corporate** (`Engineer → Manager → Business Manager → Managing Director`) and **College** (`Lecturer → Professor → HOD → Principal`) hierarchies.

## Features Implemented
1. **Login & Password Management**: First-page login with post-login password change.
2. **Eligibility & Full Leave History**: View available balances by leave type (`CASUAL`, `SICK`, `EARNED`), join date, full history since joining, and active/pending requests.
3. **Apply & Withdraw / Cancel Leave**: Specify `fromDate`, `toDate`, `reason`, `contactAddress`, and `superiorEmail` (working days exclude weekends and public holidays); withdraw `PENDING` requests or cancel `APPROVED` requests (restoring balance).
4. **Manager Approval / Rejection**: Superiors review pending applications assigned to them and approve or reject with comments.
5. **Automatic Email / Notification Inbox**: Automatic notifications are sent to both the applicant and superior on application, withdrawal, approval, rejection, auto-approval, cancellation, and periodic leave credit.
6. **Automated Periodic Leave Crediting & Auto-Approval**: Credits periodic leave quotas to all users with automatic notifications, and auto-approves overdue (`> 48h`) pending requests.
7. **Public Holiday Calendar & Report Generator**: View the organization/college holiday calendar and generate console + CSV summary reports (`reports/leave_report.csv`).

## How to Open & Run in Eclipse
1. Open **Eclipse IDE**.
2. Go to **File → Import... → General → Existing Projects into Workspace**.
3. Browse to `C:\Users\latak\OneDrive\Desktop\LeaveScheduler` and click **Finish**.
4. **Add MySQL JDBC Driver JAR:**
   - Right-click `LeaveScheduler` → **Build Path → Configure Build Path... → Libraries → Classpath → Add External JARs...**
   - Select your `mysql-connector-j-<version>.jar` and click **Apply and Close**.
5. **Configure MySQL (`db.properties` & `sql/schema.sql`):**
   - Run `sql/schema.sql` in MySQL Workbench or MySQL CLI to create the `leavescheduler` database, tables, and initial `INSERT` data (users, balances, 2026 holidays, sample applications).
   - Open `db.properties` in the project root and set `db.user` and `db.password` to your MySQL credentials.
   - You can also register additional users directly from the **Register New User** option on the login screen.
6. Expand `src/com/leavescheduler/cli/LeaveSchedulerApp.java`.
7. Right-click `LeaveSchedulerApp.java` → **Run As → Java Application**.

## Demo Accounts (Password: `pass123`)
- **Engineer:** `engineer@org.com` (Superior: `manager@org.com`)
- **Manager:** `manager@org.com` (Superior: `bm@org.com`)
- **Business Manager:** `bm@org.com` (Superior: `md@org.com`)
- **Managing Director:** `md@org.com`
- **Lecturer:** `lecturer@college.edu` (Superior: `hod@college.edu`)
- **HOD:** `hod@college.edu` (Superior: `principal@college.edu`)
- **Principal:** `principal@college.edu`
