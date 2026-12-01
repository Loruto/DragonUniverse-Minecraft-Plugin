# Multiplayer release gate — Beta 8.1 QA, Paper 26.3

## Evidence available now
- Existing eight standalone Java test suites pass on Java 21.
- New MultiplayerRulesTest passes: mutual duel isolation, 1,500 randomized bracket runs (2–16 entrants, fixed seed), and 10,000 finite fusion resource fraction checks.
- These are unit/property tests, not Bukkit event tests or client tests. The modified Bukkit classes have not been compiled against Paper. CI is supplied but has not been run.
- Environment blockers: Java 25 and Maven not installed; DNS resolution of repo.papermc.io failed. No live server or Minecraft clients were run.

## Setup
Use a disposable Paper 26.3 server, Java 25, Maven, matching vanilla Minecraft clients and a fresh test world. Back up data. Build with `mvn clean package`, install the JAR, configure the matching resource pack, and start without third-party plugins before repeating with the actual production plugin stack. Save server build, plugin version, JVM version, configs, logs and test client versions. Create two non-operator clients A/B, a third outsider C, and a separate administrator. Use administrator grants to set up tests; repeat progression tests using ordinary accounts. Turn terrain damage on only in a disposable world. No live case is marked passed yet.

## Manual integration cases (all NOT RUN)

| ID | Test | Required result |
|---|---|---|
| MP01 | Two players join, choose different races, change stats and relog | Independent profiles and correct attributes; no lost or duplicated XP or points |
| MP02 | A and B cast opposing beams; repeat with C and separate worlds | Valid collision only for eligible owners in same world; no cross-world damage |
| MP03 | A/B duel; C fires through duel or at opposing beam; repeat from A to C | C cannot damage or consume a duelist beam or participate in its clash; A cannot hit C or mobs |
| MP04 | Duel lethal melee, energy, falling damage and near-simultaneous lethal hits | Exactly one outcome; no player dies; arena returns work; next round proceeds |
| MP05 | Each fusion method, both role assignments; try simultaneous accepts from three clients | Exactly two consenting participants in one session; one visible body; correct shared stats; Potara consumes exactly one earring from each; no duplicate sessions |
| MP06 | Legs move/sprint/jump while arms independently aim, switch slots and attack | Legs cannot interact/attack; arms cannot independently walk; both see the shared HUD; no invisible-body hit or doubled damage |
| MP07 | Fusion at 0, 100 and 200 ms RTT and moderate packet loss (controlled network emulator) | No persistent rubber-banding, lost roles, unintended duplicate attacks or unexplained separation; record latency and observed corrections |
| MP08 | Fusion health/Ki/stamina changes, damage including falls, then manual separation | No extra resources from fusion or separation; no double fall damage; verify both individual inventories and restored movement |
| MP09 | Disconnect either role, death, external teleport, world change, server shutdown and restart | Both return to ordinary state; no hidden players, stale boosts or orphan displays; no duplicated earrings or items |
| MP10 | Invite, disconnect/rejoin/death/leave, then attempt acceptance; repeat for duel | Stale offer cannot be accepted; fresh consent works |
| MP11 | Rapid transformation switching, depletion, death and relog during skin lookup | No stale asynchronous skin application; original skin restored; no cross-player skin leakage |
| MP12 | Multiple fusions, cosmetic changes, Shenron summons and pack decline | Displays clean up; fallback HUD readable; pack client has correct models and text |
| MP13 | 2, 4, 8, 16 entrants plus odd counts, timeouts, forfeits, cancel and re-register | One correct champion or explicit cancellation; no duplicate rewards; players return to saved locations |
| MP14 | Terrain disabled/enabled, excluded world, protected regions, duel and loaded-chunk boundaries | Only allowed blocks affected, budgets respected, protection plugin vetoes honored; outsiders cannot grief arena (verify region protection) |
| MP15 | Restart with active play, rapid relogs, forced stop on disposable data copy | No corrupted profiles or unexpected stat grants; document any crash-window losses |
| MP16 | Survival progression without staff; SSJ4 vs God, UI and Kaioken | Correct independent paths and persistent exclusivity; Kaioken strain cannot be bypassed by relogging; no UI stacking |
| MP17 | Concurrent NPC/wish GUI use, shift-click, drag, double-click, simultaneous claim and disconnect | No inventory duplication; no free rewards or another player's selection |
| MP18 | Non-operators attempt staff commands and alternate namespaced commands | All privileged paths denied; administrator actions logged |
| MP19 | 5, 10, 20, then 30 concurrent clients or controlled test bots plus real clients | Measure TPS/MSPT, memory, entity counts and errors; target sustained 20 TPS with p95 MSPT under 50 ms on documented test hardware; no growing orphan state |

## Release decision
A successful Maven build, zero reproducible critical/high-severity failures in MP01–MP18, successful repeat of failed cases, and recorded MP19 performance are required before production. A unit-test pass cannot certify multiplayer behavior. Record each result with actual observation, timestamp, client/server versions, logs and issue number. The fusion prototype requires two human clients even if a bot load test passes. Use isolated worlds/region protection for arenas until third-party protection integration is verified. Do not claim the plugin is production-ready from this checklist alone.


## Beta 9 additional live release gates (not yet run)

1. Create two profiles concurrently, attempt rerolls/race change, reconnect; verify independent traits and release.
2. Spawn each campaign boss with two players and an outsider. Verify outsider damage is cancelled, no boss drops, correct owner gets exactly one chapter reward, boss cleans up on death/quit/teleport timeout/unload. Verify land claims and mob spawn rules.
3. Test radar against genuine dropped balls, renamed ordinary paper and distant/unloaded entities; verify no chunk generation. Verify Senzu consumption/cooldown and reconnect, including full inventory and rapid interaction.
4. Check training cancellation on teleport/death, per-type cap and persistent cooldown, flight counting only Ki flight.
5. Test launch/pursuit with region protection, spectators and PvP-disabled worlds; verify no cancelled hit launches target.
6. Two pairs of players clash concurrently, with outsider attacks, command spam, disconnect, death, world change, fusion and tournament transition. Verify boost rate, Ki deduction, winner travel, no stale sessions, no hit through terrain.
7. Check all six technique unlocks using stolen focus items, direct commands, NPC training and admin grant. Test barrier/healing restrictions and actual HUD.
8. Re-run Beta 8.1 test matrix at 2, 5, 10, 20 and 30 concurrent users; record real TPS/MSPT, memory, client latency and resource pack model rendering.


## Beta 12 regression tests (live server, pending)

- Create Android and Human on separate accounts. Run repeated abilities, charging, flight, aerial burst, transformations, dodge and beam clash; Android HUD stays ∞, Human spends normal Ki. Verify cooldowns and mastery gates. Kaioken still drains HP and stamina and ends on strain limit.
- Fuse Android/Human using each method until both role assignments occur. Both see finite shared Ki; after separation Human does not gain resources, Android returns to ∞. Test two Androids with either method: fused Ki ∞. Reconnect during fusion; no persistent shared stats or duplicated resources.
- Join with Beta 11 pack manually installed and manual-installed enabled. Check graphical HUD, self hair in F5, observer hair, all configured skin forms, rapid form switching, return to base and disconnect. Repeat with hosted pack and with pack declined (manual-installed false).
- Enter projectile view range after a shot starts, or leave its range: verify immediate initial visibility and eventual hide, no persistent models. Check two clients with different pack acceptance.
- With identical player count, location, hardware and config, capture baseline and updated spark profiles using `/spark profiler start --timeout 60` and `/spark tps`. Include idle, transformations, sustained beams, terrain impacts, fusions, and at least one periodic save window. Report TPS, MSPT and profiler link; no measured performance claim until then.
- Back up terrain; confirm default-on destruction and tournament protection. No automatic restoration.

## Beta 12 hosted pack and single-player freeze

| Case | Procedure | Required observation | Live result |
|---|---|---|---|
| Pack identity | With manual override off, offer DragonUniverse and another pack with distinct IDs. Load DragonUniverse, then decline or discard the other pack. Repeat with the outcomes reversed. | Inspect reports only DragonUniverse's hosted status. Hair, attack models and HUD glyphs follow that client's own loaded pack. Particles and text remain usable on decline. | NOT RUN |
| Reconnect and mixed viewers | A accepts, B declines. Rejoin A, swap forms rapidly, power down, cast a blast. Repeat with an intentionally failed pack URL, then with the manual override enabled. | No previous session status leaks. Inspect distinguishes hosted status from the manual assumption. Check self in F5 and observer separately, including original skin restoration. | NOT RUN |
| One-player freeze | Owner reported the server stopped responding with one player on an earlier build while the client kept running. In a disposable world record Paper build, JVM, hardware, plugins, pack status and view distance. With one player, idle through two 60-second save windows, then repeat while transforming, casting and opening a menu separately. Start the spark profiler before attempting reproduction. Capture the stall time/action, MSPT, whether the server console still responds, and the complete Server thread watchdog stack from logs/latest.log if Paper emits one. Repeat with the same world and settings on both builds before raising concurrency. | Identify which thread and operation stalls, or record that the freeze did not reproduce. Compare server tick times and client frame rate separately. | REPORTED on earlier build; cause and Beta 12 result unverified |

### Transformation lookup on an offline-mode server

- Verified in the development workspace: the Java resolver fetched signed properties with skin data for all eight configured names on 2026-12-01. The skin artwork and client refresh were not evaluated.
- Run on a disposable copy with the same proxy/authentication settings and SkinsRestorer version as the target server. Record hosted pack status, transformation skin status, active hair ID, and self/viewer visibility from `/duadmin inspect`. Compare self in F5 and a second Java client. Repeat with SkinsRestorer omitted on the copy to isolate an interaction. Do not change production authentication settings.
- Check normal and forced transforms, rapid changes, stacked Kaioken, invalid account, power-down, exhaustion, death and reconnect while loading. Original texture and account identity must be restored, and stale responses must never revive an old form. These live cases remain pending.

The supplied Purpur 26.3 / DragonUniverse Beta 9 log contains 17 ten-second watchdog dumps. In 16 the server thread was saving generated structures to YAML in RuinedStructures999. The remaining sample was in player movement. A one-player comparison with the structure plugin disabled is pending. This observation is separate from the transformation tests.
