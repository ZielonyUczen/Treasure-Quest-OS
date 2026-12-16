# P9 — Pixel Adventure

Direction: original voxel/pixel-art adventure, inspired by block-building games; no copied game assets. Retain six palettes, all game logic, QR/GPS, persistence, signing and existing P8 gate. P9 is a parallel UI branch, not evidence that P8 passed.

## P9.1 — first implementation
- Shared square panels and buttons; square launcher tiles and monospace headings.
- Procedural landscape rasterized once at 80×40, nearest-neighbour scale, crisp text caption.
- Block-shaped keys, chest and reward particles.
- Maps using ThemeStyle inherit panels and controls; geographic data and radar logic remain unchanged.
- Block compass with square rings and player marker; numeric bearing and GPS state unchanged.
- Original repeating 8×8 wood, stone and grass masks with low-opacity panel textures; PixelMaterialTest covers periodicity and theme mapping.

## P9.2 — remaining work
- Coherent original sprite atlas (16/32px), extend material textures across remaining screens, icon set, licensed pixel heading font with Polish glyphs and readable body typography.
- Polish visual QA for pixel compass/radar, mission HUD, settings, library, studio, QR and tablet landscape layouts; preserve real map readability and safety signals.
- Validate all themes, contrast, touch targets, TalkBack, rotation, large text, performance and full game flows on physical phone/tablet.
- Build/lint/emulator test before release; no signed build from unreviewed branch. No claim of visual QA until screenshots inspected.

Current state: CI started for P9; no confirmed build result or visual verification yet. Stable signing step excluded on P9. P7 and P8 are unchanged.
