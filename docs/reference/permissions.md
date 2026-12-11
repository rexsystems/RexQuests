---
title: Permissions
description: Every RexQuests permission.
sidebar:
  order: 2
---

| Permission | Default | Allows |
|---|---|---|
| `rexquests.use` | everyone | `/quests` and `/quests list` |
| `rexquests.admin` | op | `reset`, `complete`, and `reload` |

A quest with a `permission` key in `quests.yml` is only picked for players who have that permission.
