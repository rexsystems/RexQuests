---
title: How quests work
description: What players see and do.
sidebar:
  order: 1
---

1. A player joins and gets random daily and weekly quests from `quests.yml`
2. Playing moves their progress. The action bar shows it, if `progress-actionbar` is on
3. A finished quest pays its rewards, or waits in `/quests` to be claimed when `auto-claim` is off
4. Finishing every quest of a period pays the `bonus` from config.yml
5. At the reset time, the player gets new quests and a message

`/quests` shows daily quests on top and weekly quests below, each with a progress bar, rewards, and the time left. The head in the corner shows lifetime counts.

`/quests list` shows the same in chat.

Progress made in creative or spectator mode doesn't count while `ignore-creative` is on. Worlds in `disabled-worlds` count nothing.
