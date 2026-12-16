# P9 — Pixel Adventure

Direction: original voxel/pixel-art adventure, inspired by block-building games; no copied game assets. Retain six palettes, all game logic, QR/GPS, persistence, signing and existing P8 gate. P9 is a parallel UI branch, not evidence that P8 passed.

## P9.1 — first implementation
- Shared square panels and buttons; square launcher tiles and monospace headings.
- Procedural landscape rasterized once at 80×40, nearest-neighbour scale, crisp text caption.
- Block-shaped keys, chest and reward particles.
- Maps using ThemeStyle inherit panels and controls; geographic data and radar logic remain unchanged.
- Block compass with square rings and player marker; numeric bearing and GPS state unchanged.
- Original repeating 8×8 wood, stone and grass masks with low-opacity panel textures; PixelMaterialTest covers periodicity and theme mapping.

- Ten original 8×8 launcher sprites with accessible tile labels; PixelIconsTest covers masks and bounds.
- Adaptive two-pane launcher for windows ≥720 dp wide and ≥360 dp high; compact launcher retained otherwise. Not full Tablet Edition.

## P9.2 — remaining work
- Extend original sprite atlas and material textures across remaining screens, licensed pixel heading font with Polish glyphs and readable body typography.
- Polish visual QA for pixel compass/radar, mission HUD, settings, library, studio, QR and tablet landscape layouts; preserve real map readability and safety signals.
- Validate all themes, contrast, touch targets, TalkBack, rotation, large text, performance and full game flows on physical phone/tablet.
- Build/lint/emulator test before release; no signed build from unreviewed branch. No claim of visual QA until screenshots inspected.

Baseline: run 49760499492 passed build/lint/regressions and emulator integration tests after uninstalling the preflight APK. Stable signing skipped. New changes: shared sprite renderer, 13 sprites including inventory, invalid/empty inventory guard, debug QA artifact after tests. These changes need their own CI and visual review. Dedicated Tablet Edition (P10), physical tests (P8) and hardware (P13/P14) are deferred; preserve existing layouts and mechanics.
