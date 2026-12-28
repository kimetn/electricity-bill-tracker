# Electricity Bill Tracker
Local Angular + Spring application for historical Con Edison exports. All monetary projections are estimates. No live meter connection or SMS dispatch.

## Windows quick start
1. Open this folder in VS Code and choose Terminal → New Terminal. Use Node 26 with npm 11, a Java 21 JDK (set JAVA_HOME), and Git. Run `./scripts/tracker.ps1 check`, then `./scripts/tracker.ps1 install`. The Gradle wrapper downloads Gradle on first use.
2. Run `./scripts/tracker.ps1 start`. Visit http://localhost:4200 and run `./scripts/tracker.ps1 health`. For separate foreground servers use `frontend` or `backend` instead of start. Stop the background pair with `./scripts/tracker.ps1 stop`.
3. Choose Browse Files, select a local billing or quarter-hour usage CSV or ZIP and press Upload. Try an empty CSV to check rejection. Limits are 5 MiB input and 10 MiB total expanded, 32 entries. Configure backend/src/main/resources/application.properties and match the Angular limit in upload.ts. Override the Angular API injection token for other local endpoints. Only localhost:4200 is allowed cross-origin.
4. Use script actions test, test-ui, test-api or build. See LEARNING_GUIDE.md for IDE steps. If tools fail, check JAVA_HOME, npm.cmd and port conflicts. Initial downloads need internet. Keep original files outside the repository.

## Layout and API
frontend/src/app holds the original Angular screen, sample math and upload control. backend/src/main/java/tracker contains the API and ConEd adapter. postman contains local requests. scripts contains the launcher. Root Markdown files track decisions.
GET /api/health returns status UP. POST /api/files/upload requires multipart field file. Success includes validated row count. Invalid content returns 400, oversize 413. Only UTF-8 electric billing and 15-minute electric usage exports supported. No raw uploads retained. No database required for validation.

If Angular is already running, leave it open and start only the backend. Allow time for Gradle startup before health. Background logs are in .local.

## Phase 3
Upload both exports in one browser. GET /api/history reads its session. Ledger indexes bills by start and intervals by local timestamp. Latest import wins. Repeated fall labels remain incomplete. Spring sessions expire and restart clears memory.

## Phase 4
POST /api/forecast defaults to the previous cycle length and last positive-usage bill cost per kWh. It extrapolates contiguous daily mean usage. Optional start and length query parameters and JSON supply, delivery (USD/kWh), fixed (USD/cycle including fees), taxPercent replace the blended model. Enter only verified inputs. Fixed costs accrue pro rata and tax applies uniformly. Forecast.report subtracts actual cost from estimates using only the initial 7, 14 or 21 days and earlier rates.

## Phase 5
Set amount, optional start and length, select thresholds and save. POST /api/budget uses the session ledger. Budget.assess floors the nonnegative daily allowance to cents and compares the latest day with 150% of the preceding seven-day mean.

## Phase 6
POST /api/sms configures consent, phone, time and warningsOnly. Use +1 and ten digits, enable simulation, then Preview (?preview=true). Refresh history or opt out. Notifications checks every 30 seconds for yesterday in New York. One preview per observation date including manual requests. Only active session state is retained. Failed attempts are marked and suppressed.

## Phase 8
Optional accounts profile supersedes session-only storage. In pgAdmin create an empty tracker database owned by a dedicated local login. Set DB_URL to jdbc:postgresql://127.0.0.1:5432/tracker, DB_USER and DB_PASSWORD via private environment, SPRING_PROFILES_ACTIVE to accounts, then start. Flyway creates tracker_account. Register, sign in and upload. GET /api/session supplies the CSRF token for X-CSRF-TOKEN. POST register/login use form credentials under /api. POST /api/logout ends the session. Accounts maps the authenticated principal to a versioned JSONB snapshot. BCrypt hashes passwords. Protect the local database and backups, which include plaintext preferences and usage. Single instance only. After restart sign in to resume scheduled previews. For tests use a separate empty database with PG_CHECK=true and the three DB variables. Run gradlew.bat test --rerun-tasks from backend. With test servers running, install via npm.cmd install --prefix .local playwright-core at root and run node scripts/browser.cjs in Edge.

## Phase 9
See DELIVERY.md for full startup, database and folder setup. GET /api/sync reports latest complete day and local import status. FolderImport polls every minute in accounts mode only when both folder settings are present. File fingerprints survive restart. This is local automation only.
