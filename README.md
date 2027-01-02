# ZPP-Challenges

Challenges addon for [ZonePractice Pro](https://github.com/ZoneDevelopement/ZonePractice-Pro). Players switch on handicaps
before a match, such as no helmet, half the hearts or no totems. If they still win, they get better rewards. The
harder the challenges, the bigger the bonus.

## Requirements

- ZonePractice Pro newer than 8.2.0 (API level 13, API 2.16.0+)
- PlaceholderAPI (optional)

## Installation

1. Put `ZPP-Challenges-<version>.jar` in `plugins/` next to ZonePractice Pro.
2. Start the server. The config files are created in `plugins/ZPPChallenges/`.
3. Edit them and run `/challenges reload`.

The lobby item uses hotbar slot 3 (`LOBBY-ITEM.SLOT: 2` in `guis.yml`). The slot must be free in `inventories.yml` of
ZonePractice Pro. The button in the queue menus uses slot 51 (`QUEUE-BUTTON.SLOT`). `ENABLED: false` hides either one.

## How it works

Players open the menu with `/challenges`, the lobby item or the button in the ranked and unranked queue menus, and pick up to 5 challenges. Some have levels. The choice is
saved and locks when a match starts. Only the player who picked a challenge is affected.

- Bonuses add up, to at most +200%.
- A handicap only pays when it changed something: No Helmet pays nothing with a kit that has no helmet.
- A goal, such as winning within 45 seconds, only pays when it is reached. A missed goal costs nothing else.
- A lost match gives nothing extra.

There are 36 built-in challenges: armor, health, weapons, items, movement and goals.

## Which matches count

By default only the ranked and unranked queue. Duel requests, party matches and bot matches can be switched on in
`config.yml`. In matches that do not count, the handicaps are not active either.

Limits against farming, all in `config.yml`:

- no rewards for less than 20 seconds of fight time
- 3 rewarded wins per day against the same opponent
- challenges stay off when both players have the same IP address
- matches that an addon started without statistics never give rewards

Switching on duel requests makes farming easier, because friends can pick each other as opponent.

## Statistics

The plugin sends anonymous usage statistics to [bStats](https://bstats.org/plugin/bukkit/ZPP-Challenges/36425). Server owners can turn this off for all plugins in `plugins/bStats/config.yml`.

## Files

| File | Content |
|---|---|
| `config.yml` | Limits, which matches count, farming protection |
| `challenges.yml` | Every challenge. Change, switch off, delete or add your own, without code |
| `rewards.yml` | Rewards, their conditions, and milestones |
| `guis.yml` | Icons, slots, texts and sounds of the menus, the lobby item and the queue menu button |
| `messages.yml` | Chat messages |

The files explain every setting. A wrong entry in `challenges.yml` or `rewards.yml` is skipped and shown in the console.
If a file has a YAML mistake, a reload keeps the old settings.

### Rewards

| `TYPE` | Default |
|---|---|
| `XP` | On. The bonus share of the match experience: +50% on a 60 second match is 30 extra |
| `ELO_MULTIPLIER` | On. 1.1x at +100%, at most 1.2x. Only what the winner gains; the loser loses the normal amount |
| `EXTRA_MATCHES` | On. +1 ranked match today for wins at +100% or more, at most 3 a day |
| `BROADCAST` | On, from +150% |
| `COMMAND` | Examples, switched off |

## Commands and permissions

| Command | Permission | Description |
|---|---|---|
| `/challenges` (alias `/challenge`) | `zppchallenges.use` (everyone) | Open the menu |
| `/challenges reload` | `zppchallenges.admin` (op) | Reload the config files |

A challenge can have its own `PERMISSION` in `challenges.yml`.

## Placeholders

| Placeholder | Value |
|---|---|
| `%zppchallenges_active%` | Names of the active challenges |
| `%zppchallenges_active_count%` | How many are active |
| `%zppchallenges_bonus%` | Total bonus in percent |
| `%zppchallenges_wins%` | Matches won with challenges |
| `%zppchallenges_wins_<id>%` | Wins with one challenge, for example `wins_no_helmet` |

## Building

`./gradlew build` creates `build/libs/ZPP-Challenges-<version>.jar`. It uses the local `../ZPP-Api` folder when it exists;
`-PlocalApi=false` uses JitPack.
