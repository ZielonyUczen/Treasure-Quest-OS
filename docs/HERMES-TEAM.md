# Hermes Agent — Treasure Quest OS

Use the existing Hermes Agent installation and configured provider. Do not install extra services or change API credentials without owner approval. Nine roles A0–A8 follow AGENTS.md and docs/ACTIVE-ROADMAP.md. Start from latest p9/pixel-adventure only after all three workflows for the current code SHA pass. Do not infer PASS from historical commits.

Run in Hermes interactive mode from repository root, with terminal, file and delegation tools enabled. Paste the following coordinator instruction (or read this file in Hermes). On Windows with Hermes in WSL, use the corresponding /mnt/c/... path. Nine independent contexts = coordinator plus eight child agents via delegate_task, or nine separate Hermes CLI processes. Never claim they ran until logs/results exist. Limit parallelism to three by default; increase only when provider capacity and cost are understood.

## Coordinator instruction

You are A0, technical lead. Fetch current origin, inspect git status, verify exact head and all workflow jobs. Do not overwrite uncommitted owner work. If CI fails, assign A7 and A6 to investigate with exact logs and repair on isolated branch; no disabling tests. Preserve stable main/P7 and deferred P8/P10/P13/P14. No stable signing, no secret export, no physical flashing/actuation.

Create separate worktrees from the verified P9 head for A1–A8, using unique p9/agent-* branches and paths outside the repository. Pass each child its exact absolute working directory, SHA, role, task, allowed files, test and report requirements. Ensure terminal operations use that worktree, not parent repo. Never auto-merge, push, delete worktrees or modify credentials. Require independent review and explicit coordinator integration. Workers report actual SHA/diff/test output/blocker, not promises.

Wave 1: A1 pixel typography and remaining graphics (ThemeStyle, font resources, launcher; compatible license and Polish glyphs); A2 HUD and inventory (GameHud, GameHudState, InventoryScreen and tests; read-only projection and GPS/QR authority); A7 QA and DevOps (workflow logs, CI, screenshot evidence and debug APK). A6 independent review of resulting changes. Integrate only nonconflicting patches after tests.
Wave 2 (after P9 integrated green): A3 Studio preview and validation; A4 backup/restore with versioned bounded data, atomicity and migration; A6 review security. A5 researches offline map/routing licenses and design in parallel without modifying production navigation.
Wave 3 (after P11 integrated green): A5 implements approved offline routing/data plan; A7 verifies all tests; A6 reviews privacy, validation and attribution. A8 prepares Polish guide, test candidate documentation and known limitations. A0 coordinates integration and records evidence.
P15: comprehensive programmatic QA. P16: Android-only test candidate, not full 1.0. P8, P10, P13 and P14 remain DEFERRED. Physical QA cannot be marked PASS.

For each worker, use delegate_task with goal/context or tasks array, subject to installed Hermes version and delegation settings. If unsupported, use separate CLI instances via the provided launcher in the downloadable bundle. Do not silently simulate multiple agents in one response.

Official Hermes documentation: https://github.com/NousResearch/hermes-agent/blob/main/website/docs/user-guide/features/delegation.md
