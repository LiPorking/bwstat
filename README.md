# BedWars Stats — Minecraft 1.8.9 (Forge)

A small personal client-side mod for Hypixel Bed Wars. It shows information only:

- **Tab list:** each player's Bed Wars star, coloured by prestige, plus their FKDR.
- **Above heads:** the star next to the player's name.

It has no cheat detection, no reporting and no gameplay changes. It only runs while
you are on Hypixel in Bed Wars, either in a game or in a lobby.

## Hypixel API use

- Stats come from `api.hypixel.net/v2/player`, called with the owner's own API key.
- The key is **not** in this code. You enter it in game with `/bwstats key <key>`, and
  it is stored only in your local `config/bwstats.cfg`.
- Each player is looked up once when they appear in the tab list. The result is cached
  for 15 minutes, with at most 3 requests at a time. On `429` the mod waits out
  `RateLimit-Reset`, and on `403` it stops and asks for a new key.
- It does not track sessions or poll anyone continuously.

This is for my own use and is not distributed as a binary.

## Commands

| Command | |
| --- | --- |
| `/bwstats` | Show status and help |
| `/bwstats key <key>` | Set your Hypixel API key |
| `/bwstats tab` / `head` / `fkdr` | Toggle each part |
| `/bwstats clear` | Drop the cache and reload stats |

## Build

Needs a JDK 21+ to run Gradle (it compiles to Java 8):

```
./gradlew build
```

The jar is written to `build/libs/`.
