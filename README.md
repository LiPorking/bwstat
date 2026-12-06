# BedWars Stats — Minecraft 1.8.9 (Forge)

A small personal client-side mod for Hypixel Bed Wars. It shows information only:

- **Tab list:** each player's Bed Wars star, coloured by prestige.
- **Above heads:** the star on its own line above the name tag, or right after the name.

Invisible players are skipped, and the above-head line is hidden behind walls like any block.

It has no cheat detection, no reporting and no gameplay changes. It runs on Hypixel, in lobbies too; the menu can limit it to Bed Wars only.
The tab list is still drawn by vanilla, so it looks the same and keeps Lunar's icons. A small
mixin lets it use more than 20 rows per column; the mod picks the row count that fits the screen
best and only scales the list down if it still does not fit. Hypixel's `[NPC]` filler entries can be hidden.

## Hypixel API use

- Stats come from `api.hypixel.net/v2/player`, called with the owner's own API key.
- The key is **not** in this code. You enter it in game with `/bwstats key <key>`, and
  it is stored only in your local `config/bwstats.cfg`.
- Each player is looked up once when they appear in the tab list. The result is cached
  for 15 minutes, with at most 3 requests at a time. On `429` the mod waits out
  `RateLimit-Reset`, and on `403` it stops and asks for a new key.
- It does not track sessions or poll anyone continuously.

This is for my own use and is not distributed as a binary.

## Use

`/bwstats` opens a menu where you choose what to show and where:

- Stars in Tab: on / off
- Stars Above Heads: on / off
- Head Position: above the name, or next to it
- Show On Me (F5): on / off
- Star Height: 1-4 lines above the name (2 clears Lunar's "Level:" line)
- Show In: all of Hypixel, or Bed Wars only
- Tab Fits Screen: on / off (off = vanilla tab)
- Hide NPCs in Tab: on / off
- Paste API key: reads your key from the clipboard
- Reload stats

`/bwstats key <key>` sets the key from chat instead.

## Build

Needs a JDK 21+ to run Gradle (it compiles to Java 8):

```
./gradlew build
```

The jar is written to `build/libs/`.
