# Loot Alerts

An unofficial Android app for players of War Era. It reads the game's public API and shows:

- **Snipes**: the damage and hits needed for each battle prize, and the set that pays best for your health
- **Battles**: open battles and the earliest time each round can close
- **Economy**: what your factories earn, what crafting costs and sells for, and whether a finished good is worth making compared with its raw material
- **Growth**: your net worth, damage, XP and other figures over time, and when health, energy and hunger are full
- **Alerts**: an optional notification before a round closes

It is not made or endorsed by War Era.

## What it does not do

- It never asks for a password or login. An API key is optional: it stays in the app's private storage, is sent only to the game's API and is never needed.
- It never fights, trades or does anything else in the game. Every request only reads data.
- It has no ads, analytics or trackers.
- It does not send data anywhere except the requests below. Your settings and growth history stay on your phone.

## Every request it makes

All go to `https://api2.warera.io/trpc/`. You can find them all in `src/com/rog/lootalerts/Core.java`.

| Request | Why |
| --- | --- |
| `battle.getBattles` | Open battles and scores |
| `battleRanking.getRanking` | Prizes and the damage each needs |
| `battleLootSummary.getByBattleAndUser` | Damage you have already dealt |
| `country.getAllCountries` | Country names |
| `search.searchAnything`, `user.getUserLite` | Find your player by name |
| `user.getUserById` | Your public fighting stats, bars, wealth and progress |
| `inventory.fetchCurrentEquipment` | Your equipped gear and ammo, for the cost of a hit |
| `company.getCompanies`, `company.getById` | Your factories |
| `itemTrading.getPrices` | Market prices |
| `gameConfig.getGameConfig` | Recipes |
| `transaction.getPaginatedTransactions` | Gear sale prices and sales a day, only if you add an API key |

All of them are in the [official API documentation](https://api2.warera.io/docs/). The app reads the limit the game reports with each answer. It sends up to four requests a second while most of the allowance is unused, slows down after that, and always leaves the last 20 for the game itself. It never asks for the same thing twice in one refresh. About every 15 minutes, if you allow it in Settings, it also loads slowly while closed: one request every two seconds for at most eight minutes, leaving at least half the allowance unused. Tapping a battle, or the simulator button, opens a link in your browser.

## Permissions

| Permission | Why |
| --- | --- |
| Internet, network state | Read the public API |
| Notifications | Show alerts |
| Alarms, start after reboot, keep awake | Check at the right time and load prizes in the background |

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
- **Closing time**: the earliest possible. A side needs 300 points. A tick comes every 2 minutes and is worth 1 point, plus 1 for every 100 points both sides have scored together.
- **Income**: the change in your net worth as the game counts it: money, factories, goods and gear. Spending and price changes move it too.
- **Bars**: topped up once an hour, by a tenth.
- **Cost of a hit**: one round of ammo, plus 1% wear on the weapon, and on other gear unless the hit is dodged. Wear is the price minus a third of the scrap value, which is what the game gives for gear that wears out.
- **Plan**: at most one prize from each round and each battle, within the health you have when it closes. Hits in a round also count for its battle.
- **Crafting**: a random craft gives the weapon 30% of the time and each other piece 14%.
- **Economy ratio**: sale price ÷ (ingredients at market price + work paid at what the raw material earns). Above 1 is worth making. Regional bonuses, wages and tax are not counted.

## Licence

MIT. See `LICENSE`.
