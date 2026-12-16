# Treasure Quest OS — active multi-agent roadmap

Decision: 2026-12-16. Baseline 69554ef323a0619ddebd4bdd51b40ae4d089e6ff, [CI run 49 PASS](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49760499492). Existing 98 requirements: 72 implemented, 17 partial, 9 absent/unverified. Do not renumber or claim 100% by removing deferred work. New additions below are work packages, not extra counted requirements.

## Deferred (owner decision)
- P8 physical/field validation: TQ-093, TQ-095 and the 17 P8 scenarios (including migration and device checks).
- P10 dedicated tablet edition: TQ-072, TQ-094. Preserve existing adaptive launcher; no dedicated tablet redesign.
- P13 hardware acceptance/optimization: TQ-081 and physical checks of TQ-073–080. Preserve firmware.
- P14 physical chest: TQ-082–090. Preserve simulation; no actuator work.
- Full P16 1.0 remains gated on deferred acceptance. An Android-only debug/alpha candidate may be produced without pretending hardware is ready.

## Agent assignments (role briefs; no independent workers launched here)

| Agent/team | Work package | Ownership and acceptance |
|---|---|---|
| A0 Coordinator / architect | All active stages | Order dependencies; single integration queue; checklists, evidence, scoped PRs; no premature release. |
| A1 UI and pixel assets | P9 TQ-064–070 | Original sprites, materials, licensed Polish pixel headings, unified existing phone screens; six themes, accessible contrast; screenshot review. |
| A2 Gameplay UI | P9 TQ-068,071 | HUD and inventory; read-only projections of AdventureEngine, clear GPS state and virtual rewards; regression for invalid/no pack and all phases. Coordinate shared UI with A1. |
| A3 Studio | P11 TQ-018 | Preview whole adventure, mission list/map preview, QR export where appropriate; existing JSON schema or backward-compatible version; invalid draft tests. |
| A4 Persistence | P11 TQ-047 | Versioned local backup/restore; bounded input validation, atomic commit or rollback, user confirmation on overwrite, roundtrip/corrupt input and migration tests. No secrets export. |
| A5 GIS/offline | P12 TQ-034 | First compare licensed offline data/routing options; implement local area package, size/quota, attribution, cancellation and expiry; offline route vs straight-line distinction; no unsafe tile scraping or false route. Test no-network, no-data and corrupt package. |
| A6 Security / review | P9/P11/P12/P15 | Review GPS/QR authority, file import, storage, map licenses and privacy, signature handling. No physical chest authorization. |
| A7 QA / DevOps | P9/P15 TQ-091,097 | Full Gradle build/lint/unit/emulator, reproducible reports, screenshots, debug APK with SHA; negative tests; no disabled tests or release secrets on experimental branches. |
| A8 Documentation / release | P15 / P16 TQ-098 | User guide in Polish, release notes, known limitations, evidence matrix; Android-only candidate label; no full 1.0 without owner acceptance and deferred gates. |

## Execution queue
- [ ] P9.1 Shared pixel sprites and inventory guard; 13 sprites and tests; QA-only debug APK artifact. Implementation submitted with this plan; CI for new SHA pending.
- [ ] P9.2 Select and integrate compatible pixel heading font including Polish diacritics; readable body fallback; license evidence.
- [ ] P9.3 Complete phone HUD/remaining screens, inventory and themes; emulator screenshots reviewed, no gameplay changes.
- [ ] P9 gate: green integrated CI and screenshot review. No tablet-specific redesign.
- [ ] P11.1 Preview adventure and missions, non-destructive draft validation.
- [ ] P11.2 Backup/restore, atomicity and regression. Parallel with P11.1 only after interface contract; separate file ownership.
- [ ] P12.1 Offline map/routing feasibility and license review; choose local data format and bounded region sizes.
- [ ] P12.2 Implement offline package and route engine with explicit missing-data UX and tests.
- [ ] P15.1 Integrated programmatic QA, negative tests, privacy/security review, docs.
- [ ] P16 candidate: Android test build with manifest, hashes, known limits; stable release and physical QA remain gated.

## Workflow
Each agent reads latest branch, claims one task with coordinator, writes tests and scoped patch in own worktree, reports SHA, files, test results and open risks. Coordinator reviews dependencies, merges sequentially and runs full CI. A6/A7 independently review outputs when a real agent runner is available. No agent may mark its own unverified work as PASS. For P11/P12 future stage branches add CI trigger and validate signing exclusion first, or integrate on existing P9 working branch. No automatic publication.

CI maintenance: run all three workflow definitions on P9 to verify software-only compilation; P13/P14 physical work remains deferred. Hermes handoff: [HERMES-TEAM](HERMES-TEAM.md).
