# Code Review Findings

## 1. Sample dates do not match the displayed cycle

**Location:** `frontend/src/app/app.ts:18` and `frontend/src/app/app.html:4`

The sample code creates 17 readings for December 10–26, while the header claims the sample cycle runs from December 10 to January 8.

**Recommended action:** Extend the sample readings through January 8 or update the header to match the actual 17-day sample period.

## 2. Billing settings validation does not reject non-finite values

**Location:** `frontend/src/app/billing.ts:9`

The validation rejects negative or zero-length billing values, but it does not reject `NaN` or `Infinity`. Invalid values can propagate `NaN` totals or projections into the dashboard.

**Recommended action:** Validate `cycleDays`, `rate`, and `budget` with `Number.isFinite()` and verify that `cycleDays > 0`, `rate >= 0`, and `budget >= 0`.

## 3. Usage readings are not validated

**Location:** `frontend/src/app/billing.ts:10`

Negative or `NaN` kWh values are accepted. Negative usage reduces the estimated spending, while `NaN` usage propagates invalid values through calculated totals and projections.

**Recommended action:** Reject readings whose kWh value is not finite and is not greater than or equal to zero. Decide whether invalid readings should throw, be filtered, or be reported by the caller.

## Validation

- The production build passes.
- All 3 existing unit tests pass.

## Phase 2 verification
All three issues reproduced by inspection. Header now distinguishes observation dates from cycle dates. billing.ts rejects nonfinite settings and negative or nonfinite usage. Regression tests pass. Sample arithmetic is display-only.
3. Add session Ledger and history UI, merge corrections and flag DST gaps. Both builds, 4 Java and 5 Angular tests passed. Fall repeats lack offsets.
4. Add BigDecimal Forecast and dashboard projections. Test cutoff and charges. Both builds, six Java and five Angular tests passed. No eligible real backtest windows.
5. Add Budget and cycle form, threshold checks and anomaly advice. Guard zero budget and exhausted allowance. Both builds, 7 Java and 5 UI tests passed. Session only.
6. Add Spring Scheduler, Delivery interface, consent UI and deduplicated preview history. Both builds, 8 Java and 5 Angular tests passed. Local HTTP import, projection, preview and opt-out passed. No dispatch.
8. Add Spring Security accounts, BCrypt, Flyway JSONB snapshots and Angular login. Both builds, 9 Java incl PostgreSQL isolation, 5 UI and mobile Edge workflow passed. Single-process local use.
9. Add scheduled FolderImport and account binding, deduplication and freshness UI. Both builds, 10 Java and 5 Angular tests, scheduled PostgreSQL import and Edge passed. Local fallback only. Direct API and live SMS blocked.
