<p align="center">
  <img src=".github/icon.png" alt="RexQuests logo" width="128">
</p>

# RexQuests

Daily and weekly quests for Paper, Purpur, and Folia. Every player gets a few random quests from a pool you write, sees them in `/quests`, and earns money and command rewards for finishing them.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Separate daily and weekly pools in `quests.yml`, with weighted random picks and no repeats in a period
- 15 quest types: break, place, kill mobs, kill players, fish, craft, smelt, enchant, breed, tame, shear, eat, walk, play time, and XP
- Targets with wildcards, like `*_LOG` or `*_ORE`, plus per-quest permissions and worlds
- Reset time, weekly reset day, and time zone you choose
- Menu with progress bars, rewards, time until reset, and lifetime counts
- Rewards as Vault money and console commands, paid at once or claimed in the menu
- Bonus reward for finishing every quest of a period
- Anti-abuse: placed blocks don't count for break quests, ripe crops only, optional spawner mob filter, player kill cooldown, creative mode ignored
- PlaceholderAPI placeholders for progress, counts, and reset timers
- Folia safe. Player data is saved per player in `plugins/RexQuests/playerdata/`, off the main thread

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- Vault and an economy plugin, for money rewards
- PlaceholderAPI, if you want the placeholders

## Install

1. Put the jar in `plugins/`
2. Restart
3. Edit `plugins/RexQuests/config.yml` and `plugins/RexQuests/quests.yml`
4. Run `/quests reload`

## Commands

| Command | Permission |
|---|---|
| `/quests` | `rexquests.use` (opens the menu) |
| `/quests list` | `rexquests.use` |
| `/quests reset <player> [daily\|weekly\|all]` | `rexquests.admin` |
| `/quests complete <player> <quest>` | `rexquests.admin` |
| `/quests reload` | `rexquests.admin` |

Aliases: `/rexquests`, `/quest`, `/rquests`

## Documentation

The pages in [docs/](docs/index.md) drop into a Starlight site at `src/content/docs/rexquests/`. Paste `docs/sidebar.mjs` into the site sidebar.

## Build

```
mvn clean package
```

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
