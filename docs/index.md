---
title: RexQuests
description: Daily and weekly quests for Paper, Purpur, and Folia.
---

RexQuests gives every player a few random daily and weekly quests from a pool you write. Players see their quests and progress in `/quests`, and get money and command rewards when they finish.

Messages use MiniMessage. Legacy `&` codes, `&#RRGGBB`, and `#RRGGBB` also work.

## Files

```
plugins/RexQuests/
  config.yml
  quests.yml
  playerdata/<uuid>.yml
```

`config.yml` holds settings, the menu, sounds, and messages. A reload that adds missing keys writes `config.yml.bak.<timestamp>` first. Values you already set stay as they are.

`quests.yml` is the quest pool. It is never updated by the plugin, so quests you delete stay deleted.

`playerdata/` holds each player's current quests, progress, and lifetime counts. It is saved when the player leaves, every few minutes while they play, and when the server stops.

## Next

- [Installation](/rexquests/getting-started/installation/)
- [Quests](/rexquests/configuration/quests/)
- [Placeholders](/rexquests/reference/placeholders/)
