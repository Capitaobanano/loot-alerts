# Loot Alerts

An unofficial Android app for players of War Era. It reads the game's public API and shows:

- **Snipes**: the damage and hits needed for each battle prize
- **Battles**: open battles and the earliest time each round can close
- **Economy**: whether a finished good is worth making compared with its raw material
- **Alerts**: an optional notification before a round closes

It is not made or endorsed by War Era.

## What it does not do

- It never asks for a password, API key or login.
- It never fights, trades or does anything else in the game. Every request only reads data.
- It has no ads, analytics or trackers.
- It does not send data anywhere except the requests below. Your settings stay on your phone.

## Every request it makes

All go to `https://api2.warera.io/trpc/`. You can find them all in `src/com/rog/lootalerts/Core.java`.

| Request | Why |
| --- | --- |
| `battle.getBattles` | Open battles and scores |
| `battleRanking.getRanking` | Prizes and the damage each needs |
| `battleLootSummary.getByBattleAndUser` | Damage you have already dealt |
| `country.getAllCountries` | Country names |
| `search.searchAnything`, `user.getUserLite` | Find your player by name |
| `user.getUserById` | Your public attack, health and gear stats |
| `itemTrading.getPrices` | Market prices |
| `gameConfig.getGameConfig` | Recipes |

All of them are in the [official API documentation](https://api2.warera.io/docs/). The app sends at most one request a second and pauses before it reaches the game's limit. Tapping a battle, or the simulator button, opens a link in your browser.

## Permissions

| Permission | Why |
| --- | --- |
| Internet, network state | Read the public API |
| Notifications | Show alerts |
| Alarms, start after reboot, keep awake | Check at the right time in the background |

It cannot read your files, contacts, messages, location, camera or microphone.

## Build it yourself

On Ubuntu 24.04:

```
sudo apt-get install aapt apksigner zipalign dalvik-exchange libandroid-23-java libandroid-json-java openjdk-21-jdk-headless
./build.sh
./test.sh
```

The app is `out/Loot Alerts.apk`. The first build creates your own signing key, `key.jks`. Keep it private.

## Check that a download matches this code

`build.sh` prints the SHA-256 fingerprint of `classes.dex`, which holds all the app's code. Compare it with the one inside a downloaded APK:

```
unzip -p "Loot Alerts.apk" classes.dex | sha256sum
```

The same code built with the same tools should give the same fingerprint. The signature differs, because each person signs with their own key.

## How the numbers work

- **Damage per hit**: attack × (precision × (1 + crit chance × crit damage) + (1 − precision) × 0.5). Battle bonuses are not counted.
- **Closing time**: the earliest possible. A round runs longer if the losing side scores.
- **Economy ratio**: sale price ÷ (ingredients at market price + work paid at what the raw material earns). Above 1 is worth making. Regional bonuses, wages and tax are not counted.

## Licence

MIT. See `LICENSE`.
