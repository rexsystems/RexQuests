---
title: Quests
description: Writing the quest pool in quests.yml.
sidebar:
  order: 2
---

`quests.yml` has a `daily` and a `weekly` section. Each key under them is one quest, and the key is its id.

```yaml
daily:
  lumberjack:
    type: BREAK_BLOCK
    targets: ["*_LOG", "*_STEM"]
    amount: 64
    weight: 10
    name: "<#b5835a>Lumberjack"
    icon: IRON_AXE
    description:
      - "<gray>Chop {amount} logs."
    permission: ""
    worlds: []
    rewards:
      money: 400
      commands:
        - "give {player} diamond 1"
      display:
        - "<gold>$400"
        - "<aqua>1 Diamond"
```

| Key | What it does |
|---|---|
| `type` | What the quest counts. See the table below |
| `targets` | Material or entity names that count. Leave it out to count anything. `*` matches any text, so `*_LOG` is every log |
| `amount` | How many to reach |
| `weight` | How often it is picked compared to the others. `0` means never |
| `name`, `description`, `icon` | How it looks in `/quests`. `{amount}` works in the description |
| `permission` | Only players with this permission can get the quest |
| `worlds` | Only count progress in these worlds |
| `rewards.money` | Vault money |
| `rewards.commands` | Run from the console. `{player}`, `{uuid}`, and `{quest}` work here |
| `rewards.display` | Lines shown under "Rewards" in the menu. When empty, the money is shown |

## Types

| Type | Counts | Targets |
|---|---|---|
| `BREAK_BLOCK` | Blocks broken | Block materials |
| `PLACE_BLOCK` | Blocks placed | Block materials |
| `KILL_MOB` | Mobs killed | Entity types, like `ZOMBIE` |
| `KILL_PLAYER` | Players killed | None |
| `FISH` | Catches while fishing | Item materials, like `COD` |
| `CRAFT` | Items crafted, shift-click included | Item materials |
| `SMELT` | Items taken out of a furnace | Item materials |
| `ENCHANT` | Items enchanted at a table | Item materials |
| `BREED` | Animals bred | Entity types |
| `TAME` | Animals tamed | Entity types |
| `SHEAR` | Animals sheared | Entity types |
| `CONSUME` | Food eaten and potions drunk | Item materials |
| `WALK` | Blocks walked | None |
| `PLAY_TIME` | Minutes online | None |
| `GAIN_XP` | Experience points gained | None |

A player never gets the same quest twice in one period. If the pool is smaller than `amount` in config.yml, they get the whole pool.

Changing `amount` or `rewards` of a quest takes effect on `/quests reload`, also for quests players already have. Removing a quest hides it from players who have it. Use `/quests reset <player>` to give someone new quests right away.
