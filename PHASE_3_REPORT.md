# PawLife Phase 3 Android review

Base: Phase 2 commit 590bdef; GitHub Actions run 49370257539 completed successfully.
Phase 3 preserves Android-only Kotlin/Compose and the existing five navigation tabs.

- Pet detail opens a dedicated workspace with digital ID, documents, expenses, nutrition, memories and insights.
- Offline QR with name/species and opt-in contact; QR PNG and PDF health summary use Android's document creator. Sharing is deliberate file transfer, not remote collaboration. PDF includes medical history and warns that recipients can read shared information.
- Document import uses the system picker; PDF/JPEG/PNG signature allowlist, 10 MiB per file and 100 MiB vault quota. Content lives in 128 KiB SQLite chunks with foreign keys, private app storage and no persistent external URI permission. Export creates a user-selected copy. Images and PDF pages have an in-app, size-bounded preview using the platform renderer. Deleting a pet removes document metadata and chunks. This is app-private storage, not an encrypted vault or forensic secure deletion.
- Expense ledger tracks integer minor units per ISO currency, monthly budget and per-category totals; no exchange-rate assumptions.
- Nutrition tracks manually entered calories and a user-defined/veterinary goal. Existing feeding and water remain in Phase 2. Milestones are text notes with dates; photo galleries and meal nutrition databases are not included.
- Advanced insights show recorded care counts, finished GPS walk distance/time, expense totals by currency and daily calorie bar chart. Existing weight chart remains available.
- Room 2→3 adds four tables; non-destructive migration; schema 1 and 2 retained. Schema 3 must be generated and committed after CI.
- Translated 53 new labels into all 10 supported languages.
- New JVM/Robolectric tests cover exact currency, periods, QR, PDF, translations, vault, migration, deletion and milestone UI saving; Android CI is pending.
- Phase 4 cloud/roles/subscriptions not started; device tests for PDF/QR/image export and document picker, visual accessibility and localization review remain required.
