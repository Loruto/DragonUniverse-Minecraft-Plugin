# Beta 11 — Existing-system usability and visual fixes
Target: Paper 26.3, Java 25. Build with `mvn clean package`. Back up your server, replace the previous JAR, retain existing player data. Install the NEW pack and change the resource-pack URL and SHA-1 in the existing server configuration (not merely the bundled defaults).

SHA-1: `f0b21385643665bcfd4c123688815dc5d462c8e9`.

## Player flow
- New or unnamed characters see a join message directing them to `/createcharacter`.
- Select a race in the inventory, then `/name <your name>` in chat. Existing race and traits are preserved. Creation is Survival only; names are 3–20 characters. Race selection is pending until naming succeeds. Reconnect clears pending selection.
- `/du`, `/progression`, `/transform`, `/mastery` open menus. Explicit transformation arguments remain available.
- Race selection and names are validated server-side; genetic traits remain random and one-time.

## Visuals
- `resource-pack.manual-installed: true` bypasses pack acknowledgement for servers where every player has installed the matching pack manually. It does not install the pack. Prefer hosted pack with successful acknowledgement. For hosted packs keep this false.
- `visual.self-cosmetics: true` shows your own hair (check third person F5; may obstruct first-person view). Set false if necessary.
- `visual.energy-models: true` adds one lit, colored 3D moving model per projectile, retaining particle fallback. Models are block-style, not continuous cinematic beams. Actual rendering needs testing.
- Skin lookup no longer unnecessarily restores the original profile between form switches; signed textures still required. Offline lookups, network failures, invalid usernames or conflicting skin plugins can still prevent a change. Check console, online-mode and profile access. No guarantee of client skin refresh.
- Hair and other cosmetic display updates are reduced to 5 Hz, stationary teleport packets avoided, visibility changes restricted to nearby acknowledged viewers. This is not a measured TPS improvement. Extra projectile models add load, can be disabled independently.
- Permanent terrain destruction remains as in Beta 10; no regeneration.

## QA
Standalone tests pass (10 suites). Full Paper build and live rendering/performance have not been tested here. Test with two players: create character, reconnect, transform and power down repeatedly, check skin from both clients, inspect hair in F5, cast techniques with and without pack, check cleanup on disconnect and world change. Compare `/spark tps` and profiler with energy models on/off. Test protection plugins and terrain in a disposable world. Existing old pack won't have new energy models.
