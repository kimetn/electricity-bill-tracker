# Engineering lab
From the root in PowerShell, git status -sb checks branch and local changes. git ls-remote --symref origin HEAD confirmed main. In frontend, npm.cmd run build bundles the browser app and npm.cmd test -- --watch=false runs Vitest once. Baseline passed after granting the build access to parent directories. A missing summarize import in a new test caused TS2304. Adding the explicit import fixed it. In backend, .\gradlew.bat build downloads pinned Gradle, compiles with the Java toolchain and runs JUnit. See DEVELOPMENT_PROGRESS for outcomes.

## Phase 1
Open frontend/src/app/app.ts in VS Code with Ctrl+P. Follow summarize with F12. The 17 sample days are observations within a 30-day cycle. Try changing a sample value locally and inspect the two charts.

## Phase 2
Browser → HttpClient FormData → Spring MVC Api → ConEd → JSON → Angular signal
A signal tracks state and marks its readers for rendering. Angular injects HttpClient and the API token. The browser supplies the multipart boundary. finalize clears the busy flag on success or failure. @RestController serializes return values, @RequestParam binds a part, @Component registers a parser for constructor injection and @RestControllerAdvice maps failures without echoing private data. The Gradle platform aligns library versions. Archives are read without extracting entry paths. Count actual bytes because archive metadata can lie.

1. IntelliJ → File → Open → backend → Open as Gradle project. In Settings → Build Tools → Gradle select JDK 21 and wrapper. Reload Gradle. Open Tracker.java and run main with the gutter triangle. Stop the script backend first to avoid port conflicts.
2. Postman desktop → Import → Files → postman/Tracker.postman_collection.json. Use local storage without sync. Send health. For upload select Body → form-data → file → Select Files, use a synthetic export, Send and inspect JSON. Never use cloud runners or save private paths.
3. VS Code → Terminal → New Terminal → run git log -1 --oneline. In GitHub open main → Commits and compare the short hash. A local commit alone does not prove a push.
4. Practice by adding an invalid archive case to ApiTest and running the backend test action.

Questions for phase 1: What is a cycle? Why distinguish sample dates? What changes the projection? What does a pipe format? Why validate NaN?
Questions for phase 2: Who sets the boundary? Why verify CRC? What does DI replace? Why cap expanded bytes? When does finalize run?

## Phase 3
Upload both exports in one browser. GET /api/history reads its session. Ledger indexes bills by start and intervals by local timestamp. Latest import wins. Repeated fall labels remain incomplete. Spring sessions expire and restart clears memory. Practice by testing a missing day. Knowledge check: Why use a TreeMap? What is an interval? Why can a day have 92 slots? How are corrections applied? Why avoid prorating bills?

## Phase 4
POST /api/forecast defaults to the previous cycle length and last positive-usage bill cost per kWh. It extrapolates contiguous daily mean usage. Optional start and length query parameters and JSON supply, delivery (USD/kWh), fixed (USD/cycle including fees), taxPercent replace the blended model. Enter only verified inputs. Fixed costs accrue pro rata and tax applies uniformly. Forecast.report subtracts actual cost from estimates using only the initial 7, 14 or 21 days and earlier rates. Practice by testing a missing day. Knowledge check: Why decimal math? What causes leakage? When does estimation stop? How are fees allocated? What does positive error mean?

## Phase 5
Set amount, optional start and length, select thresholds and save. POST /api/budget uses the session ledger. Budget.assess floors the nonnegative daily allowance to cents and compares the latest day with 150% of the preceding seven-day mean. Practice by testing a missing day. Knowledge check: Why floor cents? What if no days remain? When is a threshold reached? Why require seven prior days? What changes when the cycle start moves?

## Phase 6
POST /api/sms configures consent, phone, time and warningsOnly. Use +1 and ten digits, enable simulation, then Preview (?preview=true). Refresh history or opt out. Notifications checks every 30 seconds for yesterday in New York. One preview per observation date including manual requests. Only active session state is retained. Failed attempts are marked and suppressed. Practice by testing a missing day. Knowledge check: Why check dates? What happens on opt-out? What prevents duplicates? Why inject delivery? Why skip missing days?
## Phase 7
A provider receipt and handset delivery are distinct. Require verified possession before activation. Practice by making the fake provider fail. Why verify numbers? What is a receipt? What prevents duplicates? How does consent expire? How do carrier charges affect feasibility?

## Phase 8
Optional accounts profile supersedes session-only storage. In pgAdmin create an empty tracker database owned by a dedicated local login. Set DB_URL to jdbc:postgresql://127.0.0.1:5432/tracker, DB_USER and DB_PASSWORD via private environment, SPRING_PROFILES_ACTIVE to accounts, then start. Flyway creates tracker_account. Register, sign in and upload. GET /api/session supplies the CSRF token for X-CSRF-TOKEN. POST register/login use form credentials under /api. POST /api/logout ends the session. Accounts maps the authenticated principal to a versioned JSONB snapshot. BCrypt hashes passwords. Protect the local database and backups, which include plaintext preferences and usage. Single instance only. After restart sign in to resume scheduled previews. For tests use a separate empty database with PG_CHECK=true and the three DB variables. Run gradlew.bat test --rerun-tasks from backend. With test servers running, install via npm.cmd install --prefix .local playwright-core at root and run node scripts/browser.cjs in Edge. Practice by testing a missing day. Knowledge check: Why hash credentials? What does CSRF protect? Who chooses the account key? Why check revisions? How does Flyway track schema changes?

## Phase 9
See DELIVERY.md for full startup, database and folder setup. GET /api/sync reports latest complete day and local import status. FolderImport polls every minute in accounts mode only when both folder settings are present. File fingerprints survive restart. This is local automation only. Practice by testing a missing day. Knowledge check: Why bind a specific account? How are reimports suppressed? What if one archive fails? What is the difference between check time and observation time? Why require customer authorization?
