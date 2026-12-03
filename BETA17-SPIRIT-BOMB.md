# Cinematic Spirit Bomb

- Voxel sphere and 3D expanding ring use the existing energy texture. Rebuild and distribute the resource pack with this update.
- Direct target receives normal technique damage; up to 12 other eligible targets receive distance-scaled splash via the existing combat pipeline. Duels retain direct-hit-only combat. Splash is also triggered at maximum projectile range.
- Terrain craters require an actual permitted block impact and are limited to 240 eligible block attempts by default (hard limit 384), maximum radius 8, four pending craters, eight attempts per crater per tick, and the existing shared terrain budget. No chunk loads or vanilla explosions. Each block passes the existing protection event and material checks.
- Blast display entities are capped at eight total, removed after 16 ticks, and use the existing ability tick. No extra repeating tasks. Resource pack required for model effects; fallback particles remain.
- Live test: full and partial charges, terrain in protected regions, duel isolation, multiple simultaneous impacts, resource pack accepted/declined, and Spark TPS profiling. Damage and crater tuning are provisional until live playtesting.
