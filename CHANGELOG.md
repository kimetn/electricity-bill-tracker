# Changes
1. Angular sample dashboard, charts, allowance and example SMS.
2. Spring Boot, Gradle, bounded upload validation, Angular picker and retry, Postman and automated tests. Clarified partial sample period and rejected invalid settings and readings.
3. Add session Ledger and history UI, merge corrections and flag DST gaps. Both builds, 4 Java and 5 Angular tests passed. Fall repeats lack offsets.
4. Add BigDecimal Forecast and dashboard projections. Test cutoff and charges. Both builds, six Java and five Angular tests passed. No eligible real backtest windows.
5. Add Budget and cycle form, threshold checks and anomaly advice. Guard zero budget and exhausted allowance. Both builds, 7 Java and 5 UI tests passed. Session only.
6. Add Spring Scheduler, Delivery interface, consent UI and deduplicated preview history. Both builds, 8 Java and 5 Angular tests passed. Local HTTP import, projection, preview and opt-out passed. No dispatch.
7. No live adapter. See BLOCKERS.md. Delivery simulation and failure status are covered in Phase 6.
8. Add Spring Security accounts, BCrypt, Flyway JSONB snapshots and Angular login. Both builds, 9 Java incl PostgreSQL isolation, 5 UI and mobile Edge workflow passed. Single-process local use.
9. Add scheduled FolderImport and account binding, deduplication and freshness UI. Both builds, 10 Java and 5 Angular tests, scheduled PostgreSQL import and Edge passed. Local fallback only. Direct API and live SMS blocked.
