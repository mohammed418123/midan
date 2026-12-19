# Receipt Dialog Implementation Plan
**Goal:** Single receipt dialog, local history, and filtered download.
**Architecture:** Reuse batch validation/transaction. Report on the chosen receipt date. Use SAF for user-selected CSV output.
**Spec:** ../specs/2026-12-20-receipt-dialog-design.md
- [ ] Add failing tests for receipt balance and CSV quoting.
- [ ] Add quick receipt path; preserve the multi-receipt workflow and schema.
- [ ] Export records or filtered results without photos, secret data or external sends.
- [ ] Run JVM tests and Android compilation when available; package source separately from APK.
