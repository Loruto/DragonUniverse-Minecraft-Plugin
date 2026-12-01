# Beta 13 — Character creation (development)

First GUI milestone. /createcharacter opens a six-race selection with distinct vanilla icons, actual racial mechanics, and a confirmation page. Confirmation is temporary until /name <name> succeeds. Existing race selections remain locked, and completed characters display their name, race, boon, flaw, and level instead of allowing a reroll. The resource pack is unchanged; this is a vanilla-inventory UI, not yet a textured custom screen.

Live QA: test all six races, cancelling and reopening confirmation, invalid name then retry, legacy profiles, attempts to reroll, clicks during duels/fusion or outside Survival, shift-click and drag, relog before and after naming, and /du after creation. Check UI at different Minecraft GUI scales. Automated tests cover the pure creation policy; live inventory behavior is pending.
