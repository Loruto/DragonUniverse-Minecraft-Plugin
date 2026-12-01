# DragonUniverse-Minecraft-Plugin
DragonUniverse is an ambitious Dragon Ball-inspired RPG plugin for Minecraft Paper 26.3, featuring racial progression, transformations, Ki-based combat, fusion, custom 3D models, permanent terrain destruction, story campaigns, and multiplayer mechanics — no client-side mods required.

DragonUniverse is an unofficial Dragon Ball-inspired RPG plugin for Minecraft Java Edition, designed for Paper 26.3 and Java 25. No client-side mod is required; a matching resource pack provides custom visuals.

**Current source version: 2.0 Beta 12.** Active development; not production-certified.

## Features

- Six races, persistent character profiles, genetic traits, attributes and training.
- Racial transformations, mutually exclusive SSJ4/divine paths, independent Ultra Instinct and stackable Kaioken with body strain.
- Android infinite Ki, energy attacks, beam struggles, aerial combat and Ki suppression.
- Dance/Potara fusion with randomized movement and combat roles.
- Player/admin menus, campaigns, boss encounters, tournaments, planet destinations, Dragon Balls, Shenron and custom equipment.
- Custom resource pack, 3D cosmetic and projectile models, graphical action-bar HUD and permanent configurable terrain damage.

Some systems are basic or still require live testing, especially skin refresh, resource-pack rendering, fusion synchronization, performance and protection-plugin compatibility.

## Build

Requirements: Java 25, Maven and network access to the Paper repository.

```sh
mvn clean package
```

Output: `target/dragonuniverse-2.0.0-beta.12-26.3.jar`.

Run dependency-free tests on Java 21 or newer: `bash tools/test_core.sh`.

## Install

Stop your Paper 26.3 server, back up worlds and plugin data, place the built JAR in `plugins/`, and restart. Remove older DragonUniverse JARs, but keep existing data when upgrading. Host the matching `DragonUniverse-resource-pack-26.3.zip` at a direct HTTPS URL and configure the URL and SHA-1 in the generated config. Terrain destruction is permanent and enabled by default; review settings before opening your world to players.

## Documentation

- [Beta 12 update and installation](BETA12-UPDATE.md)
- [Beta 11 update](BETA11-UPDATE.md)
- [Beta 10 update](BETA10-UPDATE.md)
- [Multiplayer QA checklist](MULTIPLAYER-QA.md)
- [Historical documentation](docs/HISTORY.md)

## Project status and rights

Standalone Java tests cover core mechanics, but full Beta 12 Paper compilation and real multiplayer validation are not yet confirmed. Report reproducible bugs with server version, logs and steps. Do not publish private server data or credentials.

Unofficial fan-made project; not affiliated with Dragon Ball, its rights holders, Mojang or Microsoft. The original third-party JAR and its reference files are intentionally excluded from this public import. No distribution license has been selected; public visibility is not a grant of reuse rights.
