# DragonUniverse 2.0 engineering handoff

This repository companion summarizes the owner's December 2026 master design brief for maintainers. The handoff baseline is the public Beta 12 import, commit `10e0ef8`. A **requirement** records an owner's rule. **Baseline** describes code or configuration in that import. **Planned** describes future work. Runtime acceptance requires evidence from the target server and clients.

## Requirements

- Build the existing plugin for Minecraft Java 26.3, the pinned Paper API and Java 25 with Maven. Support vanilla clients and a matching optional resource pack. Give ordinary players a usable fallback.
- Androids have infinite Ki in every energy path. Store finite numeric values. Keep health, stamina, cooldowns and progression meaningful. Baseline fusion policy gives infinite Ki only when both partners are Androids, independently of assigned role.
- After SSJ3, choosing SSJ4 permanently excludes God and Blue. Choosing God excludes SSJ4. Enforce the branch in saved unlocks, mastery and permanent administrator grants. Temporary admin force may bypass activation requirements without granting progression or changing the saved path.
- Kaioken is the only stackable enhancement. It has independent mastery, tiers and physical strain. Ultra Instinct follows independent defensive training and is exclusive while active. Learning either path must allow learning the other.
- Fusion Dance and Potara require consent, random assignment of arms/combat/inventory and legs/movement, and the same timing and control restrictions. Potara requires genuine earrings and supplies stronger temporary stats. Preserve individual inventories, clean up both participants and test both roles with human clients.
- Terrain damage is permanent and enabled by default for Survival and Creative. Protect forbidden materials, claims and tournament areas. Preserve global, world and ability controls. Bound searches, block changes and debris, operate only in loaded chunks, and never schedule regeneration.
- Prompt incomplete characters to use `/createcharacter`, offer six races graphically, then prompt for `/name <character name>`. Preserve UUID identity, one-time traits and existing profiles. Provide usable progression and transformation menus, normal-player acquisition and server-side permission checks on administrative actions.
- Prioritize existing freezes, skin/hair changes, attack models, usable GUIs, persistence and multiplayer correctness. Use a disposable world for testing. Production deployment, license selection and distribution of third-party assets require the owner's authorization.

## Where to start

| Change | Source and acceptance evidence |
|---|---|
| Profile and progression | Inspect `character/`, `data/ProfileStore.java`, `form/` and `combat/TechniqueProgression.java`. Exercise old saves, exclusive grants, one-time traits and resource limits. |
| Transformations and graphics | Inspect `visual/`, the hosted-pack request on join, and the visibility checks in `combat/Abilities.java`. Check signed skin lookup, rapid changes, F5 and observer views, base restoration, reconnect and fallback. Preserve all eight configured skin usernames. |
| Menus and onboarding | Follow `DragonUniversePlugin`, `ui/`, `rpg/RpgContent.java` and `admin/AdminCommands.java` from command through click and save. Verify locked requirements, irreversible choice confirmation, inventory ownership and permission revocation. |
| Fighting and terrain | Inspect charge, shots, clash, guard and terrain paths in `combat/`. Test resource spending, collision, cancelled events, protection, penetration and bounded cleanup. Use separate accepted/declined pack clients. |
| Fusion and activities | Inspect `fusion/`, `world/`, `rpg/` and `dragonball/`. Verify consent, role assignment, single rewards, isolation, timeout, death, disconnect, world change and restart. |
| Runtime and persistence | Profile single-player idle, saves and combat first. Compare the same activity, world, settings and hardware before increasing load. Record server tick durations, client FPS and network latency separately. Keep Bukkit mutations on the server thread. |

The Maven POM, command manifest, configuration, pack sources and executable tests define the build inputs. Consult the Beta 10–12 update notes for migrations and the multiplayer QA matrix for live cases. Historical notes can describe superseded behavior.

## Review order

1. **Beta 12 stabilization.** Verify the checkout and matching ZIP, compile on Java 25, run the assertion suites and CI. Reproduce the one-player freeze, then profile increasing concurrency. Investigate skins/hair, Ki accounting, projectile displays, menus, terrain and lifecycle cleanup before adding content.
2. **Beta 13.** Polish character, attributes, progression, transformation, technique and admin inventory menus. Provide clear prerequisites, navigation, pack fallback and one coherent HUD.
3. **Beta 14.** Make beams continuous and attacks distinct while keeping damage independent of cosmetic displays. Bound effects, enforce collision/protection and test permanent scaled impacts.
4. **Betas 15–17.** Deepen all six races, add compatible forms and expand master-specific training. Preserve earned progression and provide ordinary-player unlocks and counterplay.
5. **Beta 18.** Improve the fusion proxy and aerial controls. Gate shared flight and fused techniques on verified restoration, latency tests and two-player control.
6. **Betas 19–20.** Build differentiated campaign encounters, NPC dialogue, planet travel, Dragon Ball hunts and tournaments. Verify existing encounters and reward isolation first. Other World, factions and endgame activities are planned.
7. **Release candidate.** Require reproducible JAR/pack artifacts, migration and rollback checks, live acceptance evidence, profiling on documented hardware and resolution of release-blocking defects.

Use focused branches and reviewable PRs. Record reproduction, changes, compatibility, exact verification, limitations and artifacts. Build with `bash tools/test_core.sh` and `mvn --batch-mode --no-transfer-progress clean package`. Validate the distributed pack with `python3 tools/check_pack.py`. Headless startup, rule assertions and human-client acceptance answer different questions.
