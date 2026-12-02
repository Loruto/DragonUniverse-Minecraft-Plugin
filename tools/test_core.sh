#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
j=src/main/java/com/kodari/dragonuniverse
javac -d "$out" "$j"/character/{Profile,Stats,RacialTraits,RaceProgression,RacialSkills,RacialLegacies,LifeRules,Surnames}.java "$j"/form/{Forms,Kaioken,InstinctRules}.java "$j"/combat/{CombatMath,TechniqueProgression}.java "$j"/fusion/FusionMath.java "$j"/world/{Bracket,CombatIsolation}.java "$j"/rpg/{RpgRules,TrainingRules,MasterLessons,GravityRules}.java "$j"/visual/HostedPackRequest.java tests/*.java
for p in tests/*Test.java; do java -ea -cp "$out" "$(basename "$p" .java)"; done
