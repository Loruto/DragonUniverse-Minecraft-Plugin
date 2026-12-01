# Beta 12 — Stability and Android Ki

Paper 26.3 / Java 25. This is a source update from Beta 11; no client mods. No new resource-pack assets: use the exact Beta 11 pack (SHA-1 `f0b21385643665bcfd4c123688815dc5d462c8e9`).

## Changes

- Android Ki is unlimited, including casting, charging/releasing techniques, healing/barrier, beam boosts, flight, aerial burst, planet travel, transformation activation/upkeep, and Ultra Instinct dodging. Normal cooldowns, unlock checks, stamina, health and Kaioken body strain still apply. `/ki` and both HUD modes show ∞; charging is unnecessary. Scouters report artificial energy as unreadable. Ki stays finite in storage (no IEEE infinity in YAML or stats formulas).
- Both Androids in a fusion: infinite Ki. Mixed-race fusion: finite shared Ki no matter who gets arms; starts at the lower finite reserve fraction, and separation preserves the non-Android's existing fraction rules. This is a balance decision; either role assignment must be tested. No change to dance/Potara stats or control scheme.
- Manually installed resource packs now use the same recognition flag for HUDs as 3D models. `resource-pack.manual-installed: true` is only suitable if everyone really installed the correct pack. `/duadmin inspect <player>` shows recognized pack status and Ki/stamina. Unavailable signed skin textures now log the form and configured account; actual profile resolution and self/observer rendering need live testing. No new skin lookup provider.
- Periodic profile writes are queued every minute and drained at a bounded number each second (`performance.saves-per-second`, default 2). Existing immediate saves and shutdown saves are unchanged. Writes are still synchronous; this reduces a single large periodic burst, not total disk I/O. If more than 120 profiles are active, a full sweep may take longer than one minute at the default setting.
- Idle projectile ticks skip charge/shot allocations; new or recreated energy models immediately receive visibility, and show/hide calls are made only when viewer membership changes. Cosmetics scan visibility once per three 4-tick frames (about 0.6s at 20 TPS), but still update movement as before. No redundant empty cosmetic maps; spectators and hidden fusion legs do not emit auras.
- Character menu descriptions now describe infinite Ki. Main-menu back navigation for uncreated players redirects to character creation. Existing commands and permanent terrain destruction are retained.

## Install

1. Back up the server worlds and `plugins/DragonUniverse` data/config. Extract the source, then run `mvn clean package` from the directory with pom.xml. Target: `target/dragonuniverse-2.0.0-beta.12-26.3.jar`.
2. Stop the server; remove the previous DragonUniverse JAR; upload only the new JAR. Keep the existing data/config folder. No pack update needed if already using Beta 11. If coming from Beta 10 or earlier, replace the pack with the included ZIP, and update the URL/checksum as needed.
3. For manual packs, ensure `resource-pack.manual-installed: true` and `visual.cosmetics`, `visual.self-cosmetics`, `visual.energy-models`, `visual.hud-icons`, and `visual.graphical-hud` are true. For hosted packs use the correct URL/hash and manual-installed false. Do not overwrite your config/worlds blindly.
4. Restart. Use `/duadmin inspect <player>` to verify pack recognition. If skin changes fail, check server logs for the skin username and lookup error. The username mapping is unchanged.

## Verification

11 dependency-free Java assertion suites passed, including 10,000 repeated Android Ki spends/ticks and mixed-race fusion, Kaioken strain, finite Ki and invalid costs. These do not execute Bukkit/Paper listeners or validate Minecraft client rendering. Full Paper compilation and real server load/multiplayer testing have not been performed in this environment. See MULTIPLAYER-QA.md for test procedure; do not call production-ready until verified.

## Development build — hosted pack acknowledgement

DragonUniverse now sends a separately identified hosted pack and tracks its client status per connection. Other packs' load, decline or discard events previously changed eligibility for hair, energy displays and graphical HUDs. Staff can inspect the hosted status and see whether the manual override is active with `/duadmin inspect <player>`.

Use the existing Beta 11/12 ZIP and hosted URL. This change uses no new config keys or profile migrations. To test or roll back, stop the disposable server and swap only the plugin JAR. CI checks the ZIP against its sources, namespaced model/texture/font/sound references and configured SHA-1. The multiplayer QA matrix records pending two-client visual checks and the owner's one-player freeze report.

## Development build — transformation profile lookup

The reported server uses offline mode and SkinsRestorer. Beta 12 used a Paper profile lookup whose remote texture fetch depends on the server/proxy authentication mode. On offline-mode backends, transformation skins now resolve the configured name at the official Minecraft account endpoint, then request the signed property for that account from Mojang's session server. The worker shares lookups by account, caches successes for one hour and backs off failures for one minute. Player profiles are updated on the server thread. Online-mode servers keep the existing Paper profile lookup. The offline-mode resolver requires outbound HTTPS to `api.minecraftservices.com` and `sessionserver.mojang.com`. It uses the existing eight usernames and the existing JAR/pack installation procedure.

`/duadmin inspect <player>` now shows the lookup status or failure reason, the active cosmetic display IDs, and whether the server included the owner among their viewers. `PROFILE_SET` means Paper accepted the profile update. Check actual appearance from F5 and a second client. Hair still requires the matching pack.
