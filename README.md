# Loot Alerts

[![Downloads](https://img.shields.io/github/downloads/Capitaobanano/loot-alerts/total?label=downloads&color=4cc38a)](https://github.com/Capitaobanano/loot-alerts/releases) [![Latest version](https://img.shields.io/github/v/release/Capitaobanano/loot-alerts?label=latest)](https://github.com/Capitaobanano/loot-alerts/releases/latest)

An unofficial Android app for War Era players, made in Portugal. It works for everyone except **Portugal's enemies in the game** (see "Who can use it"): if one of them is chosen, the app notes that on the device only, shows an error, closes and stays closed. It is in English and Portuguese. It reads the game's public API and shows:

- **Snipes**: the damage and hits needed for each battle prize, and the set that pays best for your health
- **Battles**: open battles and the earliest time each round can close
- **League**: your place in the weekly league, what each paying place takes, and whether the rivals you enter can pass you
- **Gear**: whether each piece is worth more as scraps or on the market, at which hours bargains are missed, and what crafting costs and sells for
- **Economy**: whether to sell a good now or place an order, your accounts as double-entry books: profit, own capital, debit and credit, with factory upgrades as investments (with an API key), what your factories earn, and whether a finished good is worth making compared with its raw material
- **Trainer** (in Economy): which training card or trait earns most for an employee you describe, and who to train first among the employees you save
- **Flipping** (in Gear): whether a piece you found in the market is worth buying, and which pieces have sold too cheaply
- **Growth**: your net worth, damage, XP and other figures over time, when health, energy and hunger are full, and what your battles cost and gave
- **Alerts**: optional notifications before a round closes, when a prize you hold is in danger or lost, when a bar or factory storage is about to fill, and when a price passes your limit
- **Widget**: the next snipe that pays, on your home screen. Tap it to open that battle in the game

It is not made or endorsed by War Era.

## Who can use it

Twice a day the app reads from the game's public API who Portugal's enemies are. These players are shut out:

- players of a country that is at war with Portugal
- players of any country in a rival alliance, which is one with at least 3 members at war with Portugal
- the 20 players who dealt the most damage against Portugal in each of its last 10 finished battles with those countries, whatever country they play for

Players of Portugal are never shut out. Portugal's allies, countries with a defensive pact, Brazil and DR Congo are not shut out for their alliance. When a war ends or an alliance changes, the app follows.

## In a browser

The same app also runs on a computer: **https://capitaobanano.github.io/loot-alerts/**

- Alerts come only while that tab is open. There is no widget.
- Your settings, history and optional API key stay in that browser, separate from the phone app. The key is sent only to the game's API, and the page is not allowed to connect anywhere else.
- To bring your phone's history along, use "Copy to another device" in Settings on both sides.
- A web page cannot see how much of the game's request limit is left, so it sends at most 80 requests a minute of the 100 the game allows and loads more slowly than the phone app.
- The Portuguese texts are in `lang/pt.txt`. After changing them, run `python3 lang/make.py`.
- `docs/app.js` is made from the phone app's own code: `web/ToJs.java` translates it, `web/runtime.js` stands in for Android, and `web/page.js` holds the browser's own parts. `web/build.sh` builds it and `web/test.sh` runs the app's checks on it.

## What it does not do

- It never asks for a password or login. An API key is optional: it stays in the app's private storage, is sent only to the game's API and is never needed.
- It never fights, trades or does anything else in the game. Every request only reads data.
- It has no ads, analytics or trackers.
- It never moves coins. "Buy the dev a cookie" only opens a web page. Tips are optional and unlock nothing. After half an hour of use the app asks once, and never again.
- It does not send data anywhere except the requests below. Your settings, growth history, profit log and gear list stay on your phone.

The clipboard is read only when you tap "Paste league", to fill in the names of your league group, or "Paste employees", to fill in your employees.

A file is written or read only when you tap "Save a copy" or "Open a copy" and choose it. The copy never contains your API key.

## Every request it makes

All go to `https://api2.warera.io/trpc/`. You can find them all in `src/com/rog/lootalerts/Core.java`.

| Request | Why |
| --- | --- |
| `battle.getBattles` | Open battles and scores |
| `battleRanking.getRanking` | Prizes and the damage each needs |
| `battleLootSummary.getByBattleAndUser` | Damage you have dealt, and what each battle gave you |
| `country.getAllCountries` | Country names, wars, pacts and alliances |
| `mu.getById`, `battleOrder.getByBattle`, `region.getRegionsObject` | Your damage bonus in each battle: your unit's headquarters, orders for your side, bunkers, bases and regions that are cut off |
| `search.searchAnything`, `user.getUserLite` | Find your player, and the league rivals you enter, by name |
| `user.getUserById` | Your country, public fighting stats, bars, wealth and progress, and the weekly damage and stats of league rivals |
| `inventory.fetchCurrentEquipment` | Your equipped gear and ammo, for the cost of a hit, and what league rivals wear |
| `company.getCompanies`, `company.getById` | Your factories |
| `itemTrading.getPrices` | Market prices |
| `tradingOrder.getTopOrders` | The best offer for scraps, and the open orders for a good you want to sell |
| `gameConfig.getGameConfig` | Recipes |
| `transaction.getPaginatedTransactions` | Only if you add an API key: recent gear sales, and your own records of gear won, bought, crafted, sold and scrapped, and of scraps sold, your coins in and out by day, cases you opened, and the latest trades of a good you want to sell |

All of them are in the [official API documentation](https://api2.warera.io/docs/). The app reads the limit the game reports with each answer. It sends up to four requests a second while most of the allowance is unused, slows down after that, and always leaves the last 20 for the game itself. It never asks for the same thing twice in one round. All of it is done by one worker, in `Worker.java`, and the screens only show what it saved. While the app is open it does a round every minute and a half, reading only what is due. About every 15 minutes, if you allow it in Settings, it also loads slowly while closed: one request every two seconds for at most eight minutes, leaving at least half the allowance unused. Tapping a battle, or the simulator button, opens a link in your browser.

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
- **Prizes you hold**: a prize is lost when enough players pass you to push you below its last place. The app compares two readings, up to about 12 minutes apart, and assumes everyone behind you keeps that pace. DANGER means enough of them pass you before the earliest closing time. WATCH means a cushion of one or two players, half the cushion gaining, or enough players within three of your hits. Someone new can always hit hard at the end.
- **League**: the public data does not list league groups, so you enter the names each week. Pace is the damage of the last day, or the average since Monday until there are 12 hours of readings. The most a player can still do is all their health now, every hourly refill until Monday at 00:00 UTC, and all their food as cooked fish, at their average hit without battle bonuses. The game does not publish the reward multiplier. The app uses 5% more for every 5 group levels above 5, which fits every prize of the Level 5 and Level 15 groups seen so far. Other levels are untested.
- **Trainer**: an employee makes 6 points a day for each point of Production, times their bonuses, and is paid 6 points times their pay multiplier. Production from training raises the pay, and Production from traits is taken not to. Traits that change with time are averaged until age 65. A training session is worth the best card of an average hand. Card and trait effects are copied from the game's pages of 30 December 2026, and the formulas come from players' guides.
- **Scraps**: the scrap calculator only counts spare pieces at full durability. Equipped and worn ones are left out, because they give fewer scraps and sell differently. The cost of a hit still assumes a worn-out piece gives a third of its scraps.
- **Sell or scrap**: the market price is the middle of the five newest sales at full durability with exactly the same stats. If there is only one it uses that, and if there is none it uses the closest stats. Both are marked with ~. The live offers on the market are not in the public data, so the cheapest one can differ. Whenever the market pays more than the scraps it says SELL, otherwise SCRAP. For cases, a price from real openings must differ by 5% and one from your own openings by 15%.
- **How often it reads**: prize lists that close within an hour every 5 minutes, later ones every hour if you ask for them. Prices, factories, gear, money records and the league every hour, and the league every 5 minutes in its last 6 hours. Refresh reads at once. A prize list is only read as far as prizes within your hit limit, and from the second time on it starts at the page where those were.
- **Best hours to trade**: one page of sales an hour for each common to epic piece. For each hour of your day, the missed bargains seen are divided by the time those pages covered, and added up over the pieces.
- **Employees**: the public data does not show them, so you save them yourself. You can copy the text of a Workforce page such as the one on sim.warera.app and paste it; the app never contacts that site. They stay on the device and go into the copy you save.
- **Snipe profit**: hits are charged at the cost of a hit when you made them. Prizes, cases and bounty count at today's prices.
- **Crafting**: a random craft gives the weapon 30% of the time and each other piece 14%.
- **Economy ratio**: sale price ÷ (ingredients at market price + work paid at what the raw material earns). Above 1 is worth making. Regional bonuses, wages and tax are not counted.

## Licence

MIT. See `LICENSE`.

## Releases

Each version that reaches the `main` branch is published under [Releases](https://github.com/Capitaobanano/loot-alerts/releases) by `.github/workflows/build.yml`, once the owner has added the signing key. The tests must pass, and the app must carry the owner's signature, or nothing is published. A version is published once: to make a new release, raise `versionCode` and `versionName` in `AndroidManifest.xml` and add its notes to `CHANGELOG.md`.

The key is a repository secret named `SIGNING_KEY`: the `key.jks` file as base64 text. Never commit it.
