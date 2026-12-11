---
title: Placeholders
description: PlaceholderAPI tokens.
sidebar:
  order: 3
---

PlaceholderAPI has to be installed when RexQuests enables. Restart after adding it.

Replace `daily` with `weekly` for weekly quests. `<n>` is the quest's position, starting at 1.

| Placeholder | Description |
|---|---|
| `%rexquests_daily_done%` | Daily quests finished this period |
| `%rexquests_daily_total%` | Daily quests the player has |
| `%rexquests_daily_all_done%` | `true` when every daily quest is finished |
| `%rexquests_daily_reset%` | Time until new daily quests, like `5h 12m` |
| `%rexquests_daily_reset_seconds%` | The same in seconds |
| `%rexquests_daily_<n>_name%` | Quest name, with its colors |
| `%rexquests_daily_<n>_id%` | Quest id from quests.yml |
| `%rexquests_daily_<n>_progress%` | Current progress |
| `%rexquests_daily_<n>_goal%` | Amount needed |
| `%rexquests_daily_<n>_percent%` | Progress in percent |
| `%rexquests_daily_<n>_bar%` | Progress bar, with colors |
| `%rexquests_daily_<n>_completed%` | `true` or `false` |
| `%rexquests_daily_<n>_status%` | The `list-status-*` message for the quest |
| `%rexquests_completed_daily%` | Daily quests finished, all time |
| `%rexquests_completed_weekly%` | Weekly quests finished, all time |
| `%rexquests_completed_total%` | All quests finished, all time |

Player values are only known while the player is online. For offline players they return `0` or an empty text.

## Inside config.yml

Messages use `{name}` tokens, listed next to each message. `{prefix}` and `<prefix>` insert `messages.prefix`.
