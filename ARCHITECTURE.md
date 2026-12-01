# Architecture

## App boundaries

- `ui/` contains Compose screens, reusable Material components, navigation, and the Android ViewModel.
- `domain/` owns monetary parsing and formatting, reporting periods, filters, calculations, and recurrence date arithmetic.
- `data/` holds Room entities and DAO, the ledger repository, DataStore configuration, backup codec, and export adapters.
- `security/` keeps the on-device PIN verifier separate from ledger and backup data.
- `grocery/` defines the read-only reference catalog contract for a future grocery module.

## Presentation

Compose shares the financial palette, typography, vector symbols, rows, editors, and chart components between screens. Home and Insights derive chart samples from Room transactions. Money stays in integer centavos through aggregation and formatting. Chart drawing alone converts values into floating-point proportions.

Dashboard visibility and onboarding flags live in private presentation preferences. Startup records onboarding eligibility before the ledger opens. Existing installs and existing databases skip first-run guidance. The checklist uses the normal wallet, transaction, and budget editors. Room entities, migration policy, and backup compatibility remain at schema version 1.


## Financial rules

Amounts are signed or unsigned 64-bit centavos according to their role. Individual positive transactions and limits are capped at PHP 10 billion. Signed opening balances support debt. Wallet balances include every recorded entry, including recorded future dates and archived wallet balances. Monthly reports use device calendar dates and exclude transfer amounts. Transfers debit the source and credit the destination. Savings contributions are allocations and do not create ledger entries.

Each budget applies to a closed date range, with overlapping budgets blocked within the same scope. Overall and category scopes can coexist. Daily allowance divides nonnegative remaining centavos by days left in the period, including the current day. A zero budget raises an overspending warning for any positive spending, with no percentage. Category archiving preserves historical references and budget attribution.

## Persistence and background work

SQLite schema version 1 contains separate wallet, category, entry, budget, goal, contribution, bill, and payment tables. Room invalidation triggers a consistent transactional snapshot for the ViewModel. This keeps initial navigation and reports simple. Write methods use Room coroutines, and compound writes use database transactions. There are no released pre-v1 schemas. Future versions must preserve data through explicit Room migrations and fixture tests.

A scheduled occurrence has a deterministic bill/date ID. Posting the entry, recording the receipt, and advancing the schedule happen in one database transaction. The receipt survives deletion of its ledger entry so automatic posting cannot recreate it. Monthly and annual schedules use the original calendar anchor to handle short months and leap years.

WorkManager checks twice daily, and the ledger checks automatic posting on app startup. Background execution is best effort. Reminders are generic, opt-in, and subject to Android permissions and scheduling. Scheduled items default to manual payment.
