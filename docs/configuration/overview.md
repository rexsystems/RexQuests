---
title: Settings
description: Every section of config.yml.
sidebar:
  order: 1
---

| Section | What it controls |
|---|---|
| `settings` | Time zone, number and money format, auto-claim, the action bar, disabled worlds, creative mode, broadcasts, and how often data is saved |
| `daily` | How many daily quests each player gets, and the reset time |
| `weekly` | How many weekly quests each player gets, the reset day, and the reset time |
| `anti-abuse` | Placed blocks, spawner mobs, the player kill cooldown, and walking on foot |
| `bonus` | Extra money and commands for finishing every quest of a period |
| `progress-bar` | Length, symbol, and colors of the bar in the menu and placeholders |
| `menu` | The `/quests` window |
| `sounds` | Sounds for opening the menu, finishing, claiming, the bonus, and new quests. Use vanilla keys such as `entity.player.levelup` |
| `messages` | Every text the plugin sends |

## Resets

Each period is named by the date it started. When a player's stored date differs from the current one, they get new quests. This is checked when they join, open `/quests`, and once a minute while online.

```yaml
settings:
  timezone: "Europe/Bucharest"
daily:
  amount: 3
  reset-time: "06:00"
weekly:
  amount: 3
  reset-day: MONDAY
  reset-time: "06:00"
```

Leave `timezone` empty to use the server's time zone.

## Auto-claim

With `auto-claim: true`, rewards are paid the moment a quest is finished. With `false`, the quest shows "Click to claim your reward" in `/quests`, and the bonus is paid when the last quest of the period is claimed.

## Anti-abuse

- `ignore-placed-blocks` stops place-and-break farming for break quests. Placed blocks are remembered for `placed-block-memory-minutes` and are forgotten on restart. Crops always count once they are ripe, and never before
- `count-spawner-mobs: false` stops mobs from spawners counting for kill quests
- `player-kill-cooldown-seconds` stops kills on the same player counting again too soon
- `walk-on-foot-only` ignores flying, elytra, and riding for walk quests
