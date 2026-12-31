# AGENTS.md - ZPP-Challenges

Challenges addon for ZonePractice Pro. Java 25, Gradle (Kotlin DSL), Paper API, no Lombok. **Public repo:** no private
code, plans or docs from other repos.

- **API only.** Use `dev.nandi0813.api`, never core classes. Read `../ZPP-Api/src/main/java/dev/nandi0813/api/`.
- **Threads.** Everything runs on the main thread except the files in `data/PlayerDataStore`.
- **Texts** belong in `messages.yml` or `guis.yml`. `ON`, `OFF`, `YES` and `NO` are booleans in YAML: do not use them as keys.

## Layout

`src/main/java/dev/nandi0813/zppchallenges/`
- `effect/` - `Effect` (one handicap, no player state) and `Effects` (parses `EFFECTS`). A new effect type goes here and in
  the comment on top of `challenges.yml`.
- `challenge/` - the model, goals, the bonus maths and what a player has switched on (`Selection`).
- `session/` - one `Session` per player and match. `SessionManager` starts, enforces and settles it.
- `reward/` - `rewards.yml` and giving rewards.
- `gui/` - menus on top of `Menu`; all looks come from `guis.yml`.

## Things that are easy to break

- The core clears potion effects and resets health a few ticks into every round, so effects are put back in `tick`.
- Knockback: use `EntityKnockbackEvent`. For melee hits `PlayerVelocityEvent` carries the old velocity.
- The winner is not known yet in `MatchRoundEndEvent`. Rewards are decided in `EloGainEvent` or `MatchEndEvent`.
- Attribute modifiers are transient, so a crash cannot leave one on a player.

## Testing

`./gradlew build` runs the unit tests. Effects need a real server: `./deploy-to-server.sh <version>` in the workspace root.
