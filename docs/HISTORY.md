# DragonUniverse 2.0 Beta 12 — Stability and Android Ki

Current release: **Beta 12**. See [BETA12-UPDATE.md](BETA12-UPDATE.md) for current installation, changes and limitations. Beta 11 pack is unchanged. Earlier sections below are historical and may describe superseded mechanics or build names.

Build with Java 25 and `mvn clean package`; output `target/dragonuniverse-2.0.0-beta.12-26.3.jar`.

---

# DragonUniverse 2.0 Beta 9 — Campaign & Combat

Target: Paper 26.3, Java 25, Maven. Based on Beta 8.1 multiplayer QA. No client mod required. Source release; not a verified server binary.

## New features and player workflow

- `/character create <race> <name>`: creates one persistent named character, with a randomized boon and flaw. Existing players may use their existing race; old `/race` remains supported. Six boons and six flaws modify real stats. No normal reroll. Names use a restricted 3–20 character pattern.
- `/campaign`: shows current saga, boss, level and hostile kill requirements. `/campaign fight` spawns the next personal boss when ready; `/campaign abandon` cancels the encounter. Eight sequential encounters: Raditz, Nappa, Vegeta, Frieza, Perfect Cell, Majin Buu, Beerus, Jiren. Each has a custom cube head item model, dyed armor, health and phase-based shockwaves. The underlying mob is a zombie. These are personal combat chapters, not cinematic dialogue quests or custom world maps. Five-minute timeout; owner-only combat; death/disconnect/world change cancels; no ordinary boss loot from campaign entities. Maximum 12 active encounters. Staff should configure suitable combat areas and spawn protections. Players earn XP/TP from completing chapters; campaign kill objectives count hostile mobs, not bosses themselves.
- `/equipment` lists recipes; `/equipment give <id>` is admin-only and gives an item to the executing player. IDs: dragon_radar, senzu, training_weights, battle_armor, power_pole. Radar right-click scans **genuine dropped** Dragon Balls within 64 blocks in nearby loaded entities; it does not locate balls in inventories or generate hidden world balls. Senzu restores health/Ki/stamina, consumes one item, has persistent 120-second cooldown, and is unavailable in duels/fusion. Weights must be in offhand for the weights challenge. Chest armor reduces incoming entity damage 10% outside duels/fusion, and the pole adds 2 melee damage outside duels/fusion. Resource pack includes original icons; armor uses dyed leather on body and custom inventory icon, not a bespoke worn armor mesh.
- `/specialtrain meditation|gravity|weights|flight`: four base-form challenges (sneak still for 20s, gravity room for 20s with stamina drain, three hostile kills wearing weights, 60 blocks of Ki-powered flight). Reward +1 relevant attribute (capped at 100), 40 XP before traits, and 3 TP. Ten successful sessions per type, 60-second persisted recovery between successes. `/specialtrain cancel` stops a trial. `/duadmin setgravity` registers the gravity room. Legacy `/training` remains available.
- `/power <10-100>` suppresses detectable power and outgoing melee/technique damage; offensive multiplier is 0.25 + 0.75 * release fraction. Does not reduce max health/Ki or terrain impact size. The HUD and scouter show released power. Persisted across reconnects. Unavailable in fusion and duels; release setting before a duel/fusion still applies.
- `/aerial launch` arms next successful melee hit for 5 seconds (15 stamina and 3s cooldown), `/aerial pursue` accelerates toward a recent reachable target (12 stamina), `/aerial burst` boosts actual Ki flight (15 Ki). These use normal combat and velocity, not packet-level custom flight or shared fusion flight. Use outside duels/fusion.
- `/clash`: four-second interactive opposing beam collision. Each boost costs 8 Ki, 0.5s cooldown, adds 12% of the initial beam power (minimum 1). The HUD shows relative power. Winning beam continues from the clash center at reduced power; ties cancel. Session ends if either participant becomes invalid or leaves the world. Fusion arms can boost, legs cannot. 12 concurrent struggle cap; existing projectile caps remain.
- Six new techniques: Dodon Ray, Burning Attack, Hellzone Grenade, God Breaker (standard projectile/beam engine); Energy Barrier (4 seconds, 35% less incoming entity combat damage); Healing (self-heal up to 6 HP, disabled in duels/fusion). Standard level/mastery requirements and NPC training unlocks. No multi-projectile Hellzone pattern yet. Admin technique grant/config commands accept the new IDs.

## Build and installation

`bash tools/test_core.sh` runs dependency-free tests on Java 21+; `mvn clean package` requires Java 25 and Paper repository access. Intended jar: `target/dragonuniverse-2.0.0-beta.9-26.3.jar`. CI workflow is provided. Back up player YAML and worlds before migration. Existing server config should be merged with new defaults and updated pack SHA-1; do not overwrite custom config without review. Host the updated resource ZIP at a public HTTPS direct download URL. See config.yml for the new checksum. Use the same resource pack version as the plugin.

## Verification

Ten standalone Java suites passed locally. Resource-pack JSON, texture references, YAML and ZIP integrity validated. No Java 25/Maven/Paper runtime in this environment, so full server compile, rendering, actual latency, PvP interactions, spawning under claim plugins and multiplayer exploit testing remain unverified. See MULTIPLAYER-QA.md for live tests. The original JAR and previous data structure are retained for reference.

---

## Previous release documentation (historical commands/features)

# DragonUniverse 2.0 Beta 8 — Visuals & World Content (Minecraft 26.3)

**Source preview, not a compiled plugin.** Paper 26.3.build.258-stable, Java 25, Maven. The local environment only has Java 21 and no Maven; server/client integration remains untested. All seven existing core tests plus the new bracket test pass locally.

## Build and installation
1. Install Java 25 and Maven 3.9+. Run `mvn clean package` with the Paper and Maven Central repositories available.
2. Back up the entire server, worlds and player profiles. Test on a separate Paper 26.3 server before replacing the old JAR. Intended output: `target/dragonuniverse-2.0.0-beta.8-26.3.jar`.
3. Keep the existing DragonUniverse profile directory. Do not run both releases simultaneously. Original 1.0 data migration is not implemented.
4. Host the updated `DragonUniverse-resource-pack-26.3.zip` at a direct public HTTPS URL and update existing config manually:

```yaml
resource-pack:
  url: 'https://YOUR-HOST/DragonUniverse-resource-pack-26.3.zip'
  sha1: 'df13e6bc128302f4c789d72cd79390bde19bd137'
visual:
  cosmetics: true
  hud-icons: true
  graphical-hud: true
  shenron-model: true
```

Pack format 97.1. Run `python tools/build_pack.py` after asset changes and update SHA-1. Automatic pack acceptance is necessary for the new model visibility and glyph HUD; manually installing the pack alone does not set the server-side acceptance flag. Declining the pack preserves text HUD and particle wish effects.

## Beta 8 additions
- Transient, head-tracking ItemDisplay cosmetics: gold SSJ1/2, extended SSJ3, dark SSJ4, red God, blue Blue, silver Ultra Instinct, offhand scouter and visible Potara fusion earrings. No helmet replacement. Existing transformation username skins retained. Cosmetic models are shown to other pack-accepting viewers, not their wearer, to avoid first-person obstruction. Halo asset remains unused. Positioning, clipping and animation need live validation.
- Custom bitmap action-bar bars (11 steps each): health, Ki, stamina, mastery and body strain; secondary information alternates between power/form and mastery/strain. Fusion and attack charge status take priority. This is not a freely positioned full-screen overlay; vanilla GUI scale and long labels can affect fit. Native HUD remains.
- Shenron: 13 nonpersistent model segments, ten-second rising spiral, particles and sounds; max two concurrent scenes. Existing wish rewards granted immediately. No sky/weather changes, camera control or separate wish dialog. Pack-less users retain particles.
- NPC masters: `/duadmin spawnmaster`, right-click for lesson menu; techniques require proximity to a master, level and TP, or regular mastery progression. Gravity and mob training remain.
- Elite Galactic Warrior: three health phases, nearby boss bars, telegraphed shockwave with one-second warning, higher damage as HP falls. Max 16 tracked bosses. Existing boss model is a vanilla zombie; custom boss body and raid loot tables are future work.
- Tournaments: staff `/tournament open`, players `/tournament join`, staff `/tournament start`; up to 16 entrants, randomized single-elimination, one configured arena, byes, disconnect/forfeit handling, timeout by remaining health fraction, ties eliminate both. Champion earns 500 XP and 20 TP. `/tournament cancel` ends an event. Existing invite/accept sparring remains outside bracket. `/duadmin setarena a` and `b` required. Arena terrain damage blocked. No persistent ranks or spectator UI yet. Staff-run event can restore match-start resources; do not treat as ranked competitive economy until tested.
- Planet travel: `/duadmin setplanet <id>` registers an existing world location; `/planet <id>` requires level 5, base form, 50 Ki and 60-second session cooldown, and a passable destination with solid ground inside world border. No generated worlds, planet campaign or hazardous-block exhaustive checks. Cooldown not persistent across server restart.

## Verification
`bash tools/test_core.sh` exercises standalone math/progression/branch/fusion/combat and bracket code. It does not compile Bukkit controllers. ZIP, JSON, texture references and YAML checked. Test with two vanilla clients on Paper 26.3: pack accept/decline, all transformations, offhand scouter, fusion controls, model cleanup on death/logout/world change, wish at chunk borders, masters, boss telegraphs, tournament forfeits/timeouts, travel and admin terrain toggles. Keep backups. Post-processing/shaders, complete custom HUD placement, custom boss models, quest campaign, generated planets, persistent tournament rankings and production testing remain pending.

## Historical gameplay documentation (Beta 1–6)
The following sections describe previous releases. Version-specific setup references and test claims are historical, not verification of 26.3.

## Gameplay

**Beta 6 adds fusion and adventure content. Beta 5 still controls transformation paths. Older sections below are historical; see Beta 6 at the end for current behavior.**
- `/race saiyan|human|namekian|majin|android|frieza`: permanent selection. Saiyan +18% melee below 30% health; Human +1 mastery per eligible event; Namekian slow out-of-combat healing for Ki; Majin 10% incoming entity damage reduction; Android 50% bonus passive Ki regen; Frieza 15% cheaper techniques.
- `/stats`, `/stats add KI_POWER`: opens an interactive stats menu; `/stats add KI_POWER 5` spends up to five points. All seven attributes affect gameplay. `/ki charge` toggles charge; `/kifly` toggles flight, `/dash` dashes.
- `/techniques`: inventory menu; click to equip a named paper focus with a matching custom model. Right-click focus (or `/ability kamehameha`) once to begin charging and again to release. Ki Blast and Death Beam launch instantly. Charge caps at 1.8x damage / 1.4x Ki cost, and automatically releases two seconds after full charge. `/cancelcharge` aborts without cost. Techniques unlock from level and technique mastery (see Beta 4 below); no learning quests. Techniques now move through the world on a shared per-tick simulation, using swept raycasts to hit mobs or blocks. Opposing beam-class attacks can collide, cancel in a near tie, or continue with diminished power. Technique mastery increases on positive-damage hits (up to 100%, +20% damage). This is a power-based clash, not a button-mashing or steerable beam minigame.
- Melee: three-hit scaling chain within 1.8 s, +8% per step; 4 stamina per hit, lower damage when exhausted. Sneak facing an attacker to guard (8 stamina, 45% reduction); within 350 ms of starting sneak, perfect guard (85% reduction). `/vanish` blinks forward three blocks (25 stamina, 6 s cooldown, passable path required). This is not invulnerability or targeted teleportation.
- `/mastery`: form and technique progression. Hostile mob kills award XP and form mastery, and eligible hits also award form mastery. `/transform super_saiyan` unlocks after 20 base mastery, subsequent Saiyan forms require 100 previous mastery. Humans have potential_unleashed, Namekians namekian_awakening, Majins majin_awakening, Androids android_overdrive, Frieza race final_form. Transformations drain Ki, with up to 35% mastery discount on form drain. Action-bar HUD displays health, Ki, stamina, power and form/charge progress; players who accept the hosted pack receive custom icons, others receive text. Transformation effects use colored particles, title/sound bursts and optional username-based skin swaps.
- `/dragonball`: see missing stars. Hostile kills have configurable 0.5% drop chance; duplicates possible. `/dragonball wish potential|restore|training` consumes one of each of the seven stars; grants +5 attribute points, full health/Ki/stamina, or 300 XP respectively. `/dragonball spawn 1` through `7` is an OP/admin-only test command. No global unique-ball state, cooldown, radar, or Shenron model yet. These drops and mastery can be farmed; production servers need balancing and anti-farm controls.

## Validation and known limitations
`javac`/`java -ea` standalone core, combat math and stat progression assertions passed (see tests/CoreTest.java, tests/CombatTest.java and tests/StatsTest.java). ZIP integrity, YAML, JSON and image/model references validated. Full Paper compile and in-game test are blocked in this environment by missing Maven/API dependencies and unavailable external DNS. API integration is unverified. Profile files use atomic replacement where supported; save failures are logged, and file persistence remains synchronous. No production security/compatibility audit performed. Test on a private server first. Interactive clash minigames, fully custom HUD layout, NPC training, actual 3D forms, anti-farming, original data migration, and Shenron are future work.

## Beta 2 regression checklist (requires a Paper server)
- Two players with valid races cast Kamehameha and Galick Gun toward each other from 15–25 blocks apart; check stalemate or reduced-power winner. Test walls, same-direction attacks, and hits on mobs.
- Charge, release early, release at full charge, cancel, exhaust Ki, die, disconnect, change worlds, and reconnect during cooldown.
- Enable a hosted pack, accept it, inspect the HUD, and listen for charge/clash sounds. Decline the pack and confirm text fallback.
- Unlock each form and inspect aura, drain, and reset at zero Ki.
- Check PvP restrictions and third-party protection plugins in your server setup. Terrain damage is disabled by default; see Beta 4 for opt-in permanent destruction.
- Existing config.yml files can be retained; new optional keys have defaults. Update hosted pack URL and SHA-1 together.
- The simulation caps active shots globally and per player; it is not load-tested. Multi-beam collisions are resolved in simulation iteration order, one clash per projectile per tick. Full plugin integration and visual behavior require server testing.

## Beta 3 — Stats and transformation skins
- Level 1 starts at 0 XP; next-level XP starts at 100 and increases by 30 each level. Each new level grants three points. Existing saved XP, stats, unspent points and mastery are preserved; levels are recalculated from existing XP, without retroactive points. Stamina is now saved. Raw XP no longer directly inflates power level.
- Attributes range from 1 to 100. Effective investment is 100% up to 25, 60% from 26 through 60, and 30% from 61 through 100. Vitality adds 0.8 health per effective point; Agility increases movement and dash speed; Strength and Ki Power increase their respective damage; Ki Control reduces technique cost and form drain; Spirit increases max Ki and regeneration; Endurance increases stamina, recovery and entity damage resistance. The menu shows actual calculated bonuses. Health upgrades do not heal the player. Namespaced attribute modifiers are applied on join, respawn and allocation, rather than overwriting other plugins' base values.
- SSJ4 branches from mastered SSJ3, Kaioken requires 20 base mastery, and Ultra Instinct requires level 20 and 100 base mastery. Kaioken and Ultra Instinct are available to all six races. Kaioken consumes 0.5 health per second and reverts before lethal self-drain; it is a separate form, not stackable. SSJ4 2.25x, Kaioken 1.30x, UI 2.65x damage; these values are provisional balance choices. UI has no automatic dodge yet.
- Aliases: `/transform ssj`, `ssj2`, `ssj3`, `ssj4`, `ssjgod`, `ssjblue`, `ui`, `kaioken`, `base`. Existing long form IDs still work. Skins are configured under `transformation-skins.usernames` in the bundled config; copy this section into existing configs if you want to edit the defaults. All eight requested account names are supplied exactly. Unmapped racial forms retain the base appearance. Skin lookups use Paper profiles and require access to Minecraft profile services. The lookup is asynchronous, cached and copies signed texture properties only; player identity is not replaced. Pending requests are invalidated on reversion, death or disconnect. Restoration is attempted on base form, Ki exhaustion, death, disconnect and plugin disable. It uses the pre-transform texture, not a username reset. Account availability and actual skin appearance have NOT been verified; usernames can change their skins. Other skin plugins may override or conflict with this feature; no SkinsRestorer dependency is required by this implementation. The Beta 2 resource pack is unchanged and remains compatible.

### Beta 3 test checklist (Paper 1.21.1)
- Back up existing profiles and confirm XP, mastery and points carry over without duplicate awards. Test stat menu shift-clicks, drag/number keys and point cap. Compare max health, movement, damage, Ki costs, stamina and resistance before and after investment. Verify attribute bonuses don't stack on reconnect/respawn.
- Test all skin names with valid unlocks, verify that both the player and other clients see the correct skin. Switch forms quickly while lookup is pending, revert during lookup, die, disconnect, exhaust Ki and disable the plugin; confirm original skin returns. Try an unavailable account and verify transformation still works. Test any installed skin plugin for conflicts.
- Full Paper API compilation and live server verification are still pending. Standalone math tests do not test skin/profile refresh, GUI events or actual Bukkit attributes. Use a private test server before deploying.

## Beta 4 — Survival progression, admin controls and terrain destruction
This release includes all Beta 3 stat/skin changes and the Beta 2 resource pack (unchanged). Start with `/race`, then `/progression`, `/stats`, `/techniques` and `/transform list`. No operator commands are necessary to acquire any normally available form for the chosen race or any technique. Kill hostile mobs in Survival for 25 XP and 5 mastery in your current form. Positive-damage hits against hostile monsters by Survival players grant 1 form mastery at most once per 3 seconds, and technique hits grant 1 technique mastery. Human mastery gets its racial bonus. Every character level grants 3 stat points. Active form mastery maxes out at 100. Dragon Balls still drop from hostile mobs and grant wishes. These are basic training mechanics; no NPC teachers or full anti-farm protections yet.

| Form | Requirement |
|---|---|
| SSJ / Kaioken | 20 base mastery (SSJ is Saiyan-only) |
| SSJ2 | 100 SSJ mastery |
| SSJ3 | 100 SSJ2 mastery |
| SSJ4 / God | 100 SSJ3 mastery |
| Blue | 100 God mastery |
| Ultra Instinct | Level 20 and 100 base mastery, any race |
| Racial awakenings | 20 base mastery, matching race |

| Technique | Level | Prior technique mastery |
|---|---:|---|
| Ki Blast | 1 | None |
| Kamehameha | 2 | Ki Blast 5% |
| Masenko | 3 | Ki Blast 10% |
| Galick Gun | 4 | Ki Blast 10% |
| Death Beam | 5 | Ki Blast 15% |
| Destructo Disc | 6 | Ki Blast 15% |
| Special Beam Cannon | 8 | Kamehameha 15% |
| Big Bang Attack | 10 | Galick Gun 15% |
| Final Flash | 12 | Galick Gun 25% |
| Spirit Bomb | 15 | Kamehameha 30% |

Existing profiles retain their XP, points, stats and mastery; technique access is now gated by these rules, even for previously equipped items. Administrators can grant exceptions. Grants persist in YAML and revoke commands remove only the extra grant, not an earned unlock. Normal commands enforce requirements even for OPs; `/duadmin` is the explicit bypass. Admin commands support online players and the console, require `dragonuniverse.admin` (default OP), and log mutations to the server log.

```text
/duadmin help
/duadmin inspect <player>
/duadmin race <player> <race>
/duadmin stat <player> <attribute> <1-100>
/duadmin points <player> <amount-to-add>
/duadmin xp <player> <amount-to-add>
/duadmin mastery <player> <form-or-base> <0-100>
/duadmin techmastery <player> <technique> <0-100>
/duadmin unlockform <player> <form>
/duadmin revokeform <player> <form>
/duadmin transform <player> <form-or-base>
/duadmin unlocktech <player> <technique>
/duadmin revoketech <player> <technique>
/duadmin restore <player>
/duadmin giveball <player> <1-7>
/duadmin ability <id> <damage|range|cooldown> <value>
/duadmin terrain status
/duadmin terrain global on
/duadmin terrain world world on
/duadmin terrain ability kamehameha on
/duadmin terrain radius 2
/duadmin terrain limit 8
/duadmin terrain budget 24
```
Forced transformations bypass race-specific form, mastery, level and activation Ki requirements, but the player needs a selected race and must be alive and not spectating. They refill Ki and drain normally afterwards. They do not permanently unlock the form. Use `unlockform` for a persistent exception. Admin ability settings apply to future charges, and config changes persist. `restore` fills health, Ki and stamina. `giveball` creates one authentic numbered ball.

Terrain damage requires BOTH global enabled and the current world allowlisted. By default Ki Blast and Death Beam cannot damage terrain, others can when terrain is enabled. Block impact, not entity impact, triggers permanent edits using `Player.breakBlock` (ordinary break events, normal drops/tool behavior). Only Survival casts, loaded chunks, blocks within the world border, and the intersection of the config allowlist and built-in natural-block safety list qualify. Default limits are 2 block radius, 8 attempts per impact, and 24 attempts per tick globally. No explosion entities, automatic block restoration, or guaranteed compatibility with all claim plugins. Natural materials used in buildings may be destroyed too. Test protection plugins and make world backups before enabling. Disable with `/duadmin terrain global off`.

### Beta 4 validation
All four standalone Java suites (CoreTest, CombatTest, StatsTest, ProgressionTest) passed with assertions enabled on Java 21. YAML parsed, resource pack archive integrity and SHA-1 verified. Full Paper build and live testing remain unverified: Maven/Paper API dependencies are unavailable in this environment. Test ordinary users cannot force forms or cast locked techniques via either command or item; test admin grants/revokes survive reconnect and force transformations do not grant them. Test protected claims, non-allowlisted worlds, block caps, material restrictions, creative/spectator casts, and restart persistence. For skin swaps verify all eight account textures with an online server; profile service availability is not verified. The pack remains unchanged.


## Beta 5 — Independent paths and permanent Saiyan choice

There are three independent progression paths, and Kaioken and Ultra Instinct can be unlocked on either Saiyan branch (and by the other races). Ultra Instinct cannot be combined with any primary form or Kaioken. Kaioken is a separate boost state, compatible with base and non-UI forms; it preserves the underlying form skin when stacked, with a red overlay aura. Base Kaioken uses the configured Goku_Kakarotto skin. All previous configured skins remain unchanged.

### Normal player progression
- Saiyan: 20 base mastery -> SSJ -> 100% SSJ -> SSJ2 -> 100% SSJ2 -> SSJ3. At 100% SSJ3 mastery select `/transform choose ssj4` (PRIMAL) OR `/transform choose ssjgod` (DIVINE). The selection is permanent, saved in the player YAML, and does not activate the form. Activate with `/transform ssj4` or `/transform ssjgod`. Primal locks both God and Blue. Divine locks SSJ4; master God to 100% to unlock Blue. `/transform list` reports eligible choices, unlocks and permanent lockouts.
- Kaioken: 20 base mastery, then 0/20/40/75/100% Kaioken mastery for x1/x2/x3/x10/x20 respectively. Combat while Kaioken is active trains Kaioken; a stacked primary form also earns its own mastery. `/kaioken list`, `/kaioken 1|2|3|10|20`, `/kaioken off`. The existing `/transform kaioken` alias starts tier 1. `/transform base` turns off both the form and Kaioken. `/kaioken off` preserves the primary form.
- Ultra Instinct: level 20, 100% base mastery and 30 eligible perfect guards against hostile mobs in unboosted base form, at least three seconds apart. No Saiyan or Kaioken mastery required. `/transform ui`. UI has no automatic dodge yet.

| Kaioken tier | Damage multiplier | Ki/sec before reductions | Stamina/sec before reductions | Initial health/sec | Strain/sec before reductions |
|---|---:|---:|---:|---:|---:|
| x1 | 1.30 | 2.5 | 4 | 0.5 | 2 |
| x2 | 1.45 | 4 | 6 | 0.8 | 3 |
| x3 | 1.60 | 6 | 9 | 1.2 | 5 |
| x10 | 1.90 | 10 | 15 | 2 | 9 |
| x20 | 2.20 | 16 | 24 | 3 | 16 |

Tier names are anime-inspired, not literal 20x damage. Mastery and Endurance mitigate strain, health and stamina drain; Ki Control reduces Ki drain. Health drain grows with accumulated strain. Kaioken stops at 100 strain, zero stamina, or low health (15% max HP, minimum 2 HP). Zero Ki ends all forms. Strain recovers by 2 per second when Kaioken is off, persists through reconnect, and blocks reactivation at 30% or higher. Stamina regen is halved at high strain. Self-drain has a nonlethal floor; enemies can still kill the player.

### Admin behavior and migration
`/duadmin kaioken <player> <1|2|3|10|20|off>` forces Kaioken tiers (UI remains incompatible). `/duadmin mastery <player> instinct <0-100>` adjusts independent instinct mastery. `/duadmin transform <player> ssj4|ssjgod|ssjblue` temporarily bypasses unlocks without selecting or changing the saved branch. Opposing forced branch forms cannot earn primary-form mastery. `/duadmin unlockform` permanently grants a form and selects its branch if unchosen; it rejects conflicting branch grants. No normal or admin grant command unlocks both. Revoking a grant does not reset the branch. Existing Beta 4 profiles with no branch key are migrated from grants/mastery: any Blue evidence wins Divine; otherwise the greater branch mastery plus grant evidence wins (Divine on nonzero ties); no evidence leaves the choice open. Historical mastery/grants are kept but blocked on the opposing branch. Back up profiles first. Previously used forms with no mastery or grant cannot be detected.

### Validation
Six standalone Java 21 suites with assertions enabled: CoreTest, StatsTest, CombatTest, ProgressionTest, KaiokenTest, PathTest. This tests formulas, progression, path choice, grant conflicts and migration logic, not the actual Paper server event lifecycle or disk persistence. Resource pack unchanged. Full Paper compilation and live server verification remain pending (Maven/Paper dependency unavailable). Test profile reload, both branch choices, force versus grant, Kaioken drain and power-down, UI incompatibility, and all skin swaps on a private Paper 1.21.1 server before deployment.

## Beta 6 — Shared Body and Adventure update (current)

### Fusion
Both players must have a race, be alive in survival, within three blocks, in base form without Kaioken, not mounted, flying, gliding, swimming, in a duel, or recovering from fusion. No admin unlock needed. Both methods last **five minutes** with a three-minute cooldown (in memory, survives reconnect during server uptime, not restart). Both randomly assign the same two roles: **arms** is the visible vanilla player body; **legs** is a hidden player synchronized with it. Both receive the shared body's HP/Ki/stamina/power HUD and their own role label. Arms controls camera aim, attacks, guarding, inventory, hotbar, item use and techniques. Legs controls walking, sprinting and jumping with native movement. Arms translation is suppressed and the body is teleported to the legs controller's position with arms yaw/pitch preserved. Legs cannot attack, use items, interact with inventories, break/place blocks, or run unrelated commands. No client mod required. Fusion is ground-based; flying/gliding/mounting or external teleport ends the session. Players keep their own inventories; the visible body's equipment and learned techniques are the arms player's. This is not a literal two-client vanilla entity, and may feel jittery. Knockback, anti-cheat, teleports, claims, camera perspective, swimming, and two-client latency must be tested. Fusion requires both players' consent. Either may end it; death/disconnect/timeout/server shutdown also ends it. If the visible body dies the arms player dies normally, and the legs player is separated at minimum health rather than automatically killed. Damage to legs is cancelled; fall damage is relayed to the body. Hidden partner is excluded from energy raycasts and mob targeting is redirected. Other plugins can still interfere. No shared inventory or automatic combined skin. No transformation stacking during fusion (base-only), keeping existing SSJ4/God exclusion and Ultra Instinct rules intact. All temporary fusion attributes are excluded from permanent stat saves. Shared health/Ki/stamina start at the lower participant's percentage and separation does not restore lost resources; both earn split hostile-kill XP (13 arms, 12 legs); mastery training paused. Crash recovery has not been tested.

- `/fusion invite <player> dance` -> other player `/fusion accept <inviter>` -> face each other and sneak for two seconds within three blocks.
- `/fusion invite <player> potara` -> other player `/fusion accept <inviter>`. Each participant needs a genuine crafted Potara Earring, consumed on success. Recipe (gold ingot G, emerald E, gold nugget N; spaces empty):

```
 G 
GEG
 N 
```

- `/fusion status`, `/fusion leave`. Potara and Dance share all controls, duration, cooldown and restrictions. Difference in power: effective fused investment = `(effective_A + effective_B + 2) * method multiplier` (Dance 1.15, Potara 1.35); the melee/energy formula also uses the method multiplier. Individual hard caps for movement and resistance still apply. The actual damage gain depends on existing stats, gear, racial passives and Zenkai. Potara is stronger, not a literal lore multiplier.
- Staff: `/duadmin givepotara <player>`, `/duadmin endfusion <player>`, `/duadmin givescouter <player>`. Admin mutations targeting active fusion participants are blocked until separation. Set `fusion.enabled: false` to disable new fusions.

### Adventure systems
- **Ultra Instinct:** 30% automatic dodge chance at zero UI mastery, rising to 70% at full mastery. Successful dodges consume 12 Ki and 18 stamina, with 1.25s cooldown. Only entity attacks; not fall/environmental damage. Existing independent unlock requirements unchanged.
- **Zenkai:** Saiyans who cross below 15% HP from a nonlethal hostile mob attack, survive 30 seconds and recover to 50% health within the next two minutes gain +2% permanent melee and energy damage (maximum ten boosts, 30-minute real-time cooldown). Unboosted base recovery also gives 10 base mastery toward SSJ awakening. No bypass of the mutually exclusive Saiyan paths.
- **Training:** `/training` shows repeatable kill quest; defeat five hostile mobs and `/training claim` for 5 TP and 75 XP. `/training learn <technique>` buys an unlocked-level technique with TP instead of prerequisite mastery (cost max(5, level*3)). `/duadmin spawnmaster` places a named villager who shows the training menu text. `/duadmin setgravity` sets a gravity training room at the admin's location; `/training gravity` starts a 30-second stamina challenge within eight blocks, in unboosted base form. Complete for 3 TP and 40 XP. These are repeatable challenges, not a full authored quest campaign.
- **Scouter:** craft with `IGI` above ` R ` (iron ingots, green stained glass pane, redstone). Hold/right-click or `/scouter` with one in inventory to read the five nearest visible players within the scan box, with their power, form and distance. No actual wearable model or custom key bindings.
- **Shenron:** successful seven-ball wish plays a green spiraling particle animation and dragon growl. No physical animated dragon model, weather changes, or additional wish types.
- **Elite boss:** rare hostile kill event (0.2% by default) spawns an Elite Galactic Warrior zombie if no nearby tagged boss. Set `adventure.random-bosses: false` to disable. `/duadmin spawnboss` manually spawns one. 160 HP, 12 base attack, 350 bonus XP and 15 TP for an eligible solo survival kill. No custom boss AI/model.
- **Planets:** admins stand at a destination in an existing loaded world and run `/duadmin setplanet <id>`; normal players `/planet` and `/planet <id>` (level 5, 50 Ki). No planet generation, custom maps, spaceships, or actual space travel simulation.
- **Sparring arena:** admins `/duadmin setarena a` and `/duadmin setarena b` at two safe spawns in the same dedicated world/arena; players `/tournament invite <player>` and `/tournament accept <player>`. One duel at a time; lethal damage cancelled and participants returned to original locations. Three minute limit, 40-block arena boundary, `/tournament leave` to forfeit. External protection plugins and terrain destruction still require configuration; disable terrain damage in the arena world. This is an opt-in 1v1 prototype, not a tournament bracket, ranking or reward system.

### Testing
Seven standalone test suites passed with Java 21 assertions enabled (including FusionTest). The actual Paper API build is **not verified** (dependency DNS unavailable); no two-client test or live server was run. Required live tests: invitations including failed consent/expired requests; both random roles; moving/jumping/sprinting while arms aims and punches; hotbar switching and beam casting; shared health and energy; no item duplication; damage/knockback, fall, world borders and claims; partner disconnect/death/reconnect, admin termination and server stop; potara consumption and cooldown; ordinary transformations and skin restoration after defusing; recipe and resource pack model correctness; UI dodge and Zenkai; training claims; planet and duel setup, damage isolation and return teleport. If repeated teleport synchronization conflicts with anti-cheat, disable fusion rather than deploying untested. Existing Beta 5 paths/skin mappings/terrain commands are retained. The pack now includes two new 32x32 icons (Potara and Scouter), 19 item models total excluding vanilla fallback; recalculate SHA-1 after regenerating it.

## Beta 8.1 multiplayer QA patch

See [MULTIPLAYER-QA.md](MULTIPLAYER-QA.md) for evidence, live-server test cases and release gates. This revision adds a shared duel isolation predicate for energy ray traces and beam collisions; clears pending fusion and duel invites on death, disconnect, leave and successful pairing; and rejects outsider duel damage earlier in event processing. The nine pure Java test suites pass, but full Paper compilation and real client testing remain pending. A GitHub Actions build workflow is included (not yet executed). The resource pack is unchanged from Beta 8.

## Beta 10
See [BETA10-UPDATE.md](BETA10-UPDATE.md) for updated defaults and installation.
