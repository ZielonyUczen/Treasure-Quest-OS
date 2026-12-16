# Treasure Quest OS — instructions for coding agents

Read docs/ACTIVE-ROADMAP.md, docs/MASTER-CHECKLIST.md and the current module docs before modifying code.

- Owner decision 2026-12-16: P8 (physical validation), P10 (dedicated tablet edition), P13 (physical ESP32) and P14 (physical chest) are DEFERRED. Preserve their code/docs; no flashing, actuator integration, hardware changes or dedicated tablet work.
- Active software scope: P9 -> P11 -> P12 -> P15 -> Android test candidate. Full 1.0 requires deferred gates; no claim of completed physical tests.
- Keep main, p7/adventure-ui and p8/field-validation unchanged. Use isolated worktrees/branches for assigned tasks; coordinator integrates after review; no force pushes. Until CI branch filters are extended and reviewed, use p9/agent-* branches for active work.
- Android is the sole gameplay authority. Do not weaken GPS/QR/mission authorization, change save semantics without migration tests, or expose secrets/location data. Do not enable stable signing for experimental branches.
- One work package per change. Inspect current files before edits; document assumptions, tests, exact commit and CI URL. Failures and missing evidence remain OPEN/BLOCKED. No skipping tests, no fabricated progress.
- No copied Minecraft assets. Original sprites or assets with explicit compatible licenses; preserve attribution and Polish glyphs. Keep readable body text and accessible controls.
- Coordinator must avoid concurrent edits to shared UI or CI. Do not self-approve changes to security, storage or routing. Follow the roadmap ownership and acceptance criteria.

Definition of done: scoped implementation + targeted regression + full CI on integrated SHA + relevant screenshot review + documentation; physical acceptance only when resumed by owner.
