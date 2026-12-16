# P7.4.1.a implementation plan and record
1. Write AdventureGraphicsTest, run javac without core (expected missing symbol). Local result: exit 1, missing AdventureGraphics.
2. Add pure core; run javac and java. Local result: exit 0; 6 palettes, 5 aspect ratios, invalid dimensions and blend checks passed. Tested source SHA256 bb28840bc424e47226cb73e73f3a1b12967f9168da938936cf638a35020577ab; test SHA256 dbb8b188c40eeb710b2c071fe90e2b322ee18207f9ceb17352932aec0c908ca9.
3. Add shared AdventureCanvas, replace duplicate covers and route primary button contrast through core; do not alter actions. Author review only; no independent reviewer available.
4. Extend Android CI and publish on p7/adventure-ui; verify branch and CI state. Android build and visual QA are separate gates; no merge until validated. No local Android SDK build in this session.
Next: P7.4.1.b scene generator, then c icon pack, d card decorations, e theme adapters, f final launcher integration. Current shared cover is a preliminary integration only.
