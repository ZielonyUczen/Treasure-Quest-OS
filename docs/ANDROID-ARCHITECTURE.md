# Android architecture — ARCH-01

Status: proposed incremental refactor; CI and screenshot review required. Base: 6563ade6a6268a71dfdc719891c13955bd350113.

## Decision

Keep the native Android field engine authoritative. Godot is a separate virtual renderer/prototype until a validated, versioned bridge exists. Do not mix simulated coordinates or progress with WGS84/GPS/QR evidence. Do not change the P7 save format or package schema in this slice.

Dependencies: presentation -> application orchestration -> domain rules and adapter interfaces. Android implementations of location, storage, audio, network and mapping sit behind those boundaries. Start with package-local extraction in Java; defer new Gradle modules and language migration until interfaces and characterization tests are established.

## Incremental migration

| ID | Slice | Acceptance |
|---|---|---|
| ARCH-01 | Settings presentation and typed actions | Existing action order/behavior preserved except version bug; actual installed package version displayed; Espresso regression |
| ARCH-02 | Lifecycle and navigation coordinator | Home/game/map/Studio recreation and back navigation regression; no changed GPS authorization |
| ARCH-03 | GPS/navigation adapter | Existing GpsGate/Calibration semantics unchanged, stale fix tests and lifecycle cleanup |
| ARCH-04 | Quest session facade and view state | Existing AdventureEngine remains authority; UI observes immutable state; GPS/QR/solo/team tests |
| ARCH-05 | Persistence interfaces and restore transaction | Explicit migration and rollback tests; no unreviewed data format changes |
| ARCH-06 | Multiplayer and companion adapters | Host-side authorization review; no physical output or secrets; replay/negative tests |
| ARCH-07 | Shared scenario schema/renderer contract | Versioned backwards compatibility, virtual progress isolated from field progress, independent Godot CI |
| ARCH-08 | Package/module split | Enforce dependency direction with tests, reproducible build, screenshot review |

Each slice uses a separate PR, targeted regressions and full Android CI. No merging without review. P8/P10/P13/P14 remain deferred. Stable signing and hardware are out of scope.

## ARCH-01 implementation

SettingsMenu owns the dialog, label-to-action mapping and installed version presentation. MainActivity delegates using an enum, retaining existing state-dependent guards. New Espresso regression checks the installed version. No changes to GPS, gameplay, backups, multiplayer, firmware, Gradle or workflows. No claim of test success until CI completes.
