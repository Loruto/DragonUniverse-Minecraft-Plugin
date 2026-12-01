# Beta 13 — Character creation (development)

First GUI milestone. /createcharacter opens a six-race selection with distinct vanilla icons, actual racial mechanics, and a confirmation page. Confirmation is temporary until /name <name> succeeds. Existing race selections remain locked, and completed characters display their name, race, boon, flaw, and level instead of allowing a reroll. The resource pack is unchanged; this is a vanilla-inventory UI, not yet a textured custom screen.

Live QA: test all six races, cancelling and reopening confirmation, invalid name then retry, legacy profiles, attempts to reroll, clicks during duels/fusion or outside Survival, shift-click and drag, relog before and after naming, and /du after creation. Check UI at different Minecraft GUI scales. Automated tests cover the pure creation policy; live inventory behavior is pending.

## Warrior tutorial and item retention

Every join and respawn checks for a marked written Warrior's Guide in the player's inventory and grants one only if absent and there is room. /tutorial opens a virtual copy even with a full inventory; accessible from /du and progression. The 17 pages explain existing mechanics. No resource pack changes. All existing tagged item categories (guide, technique focus, RPG gear including consumables, scouter, Potara, Dragon Balls) are non-droppable by the player and selectively retained with Paper's death event. Ordinary items still obey normal server rules. Consumable use, recipes, and chest transfers remain allowed; this is not a blanket lock against other plugins or administrative inventory clearing. Guide replacement after storage is harmless; no global uniqueness is claimed.

Live QA: first join, existing player, repeated reconnect/death with keepInventory on/off, full inventory, Q/Ctrl+Q and cursor drops, tagged item stacks alongside ordinary items, book readability, guide in offhand, consumption of Senzu/Potara/Dragon Balls, and ability focus usable after respawn. Check death-management plugin compatibility. No live result yet.
