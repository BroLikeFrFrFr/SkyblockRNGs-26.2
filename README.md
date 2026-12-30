# SkyblockRNGs

A client-side Fabric mod for Minecraft 26.2. When you get a rare drop in Hypixel SkyBlock, the item pops up in front of you the way a Totem of Undying does, with a glow, light rays and particles in the colour of the item's rarity.

- 199 rare drops from 17 sources, with 42 dyes, and the base chance of each one. Common and guaranteed items are left out. Drops worth less than 15M coins play no animation by default, except for a few wanted ones such as the Mythological Dye. You can change that limit and every single item.
- Shows the chance of the drop on the animation, for the mob or place it came from, with your Magic Find when the drop message says it.
- Click an item in the menu to see everything that drops it, with the chance of each one and a calculator for your real chance.
- Shows what the drop is worth after the reveal, from prices that compare the lowest BIN with real sales.
- Diamond trophy fish and trophy frogs play the animation too. The other tiers do not.
- Works with the High Class Archfiend Helmet: a doubled drop shows how many you got, and a deleted one can say so. See [Settings](#settings).
- Items look the way they do in SkyBlock: a Warden Heart looks like a Warden Heart. See [Textures](#textures).
- Checklists of every item: one with how many you dropped, and one to check off what you have. See [Checklists](#checklists).
- `/srng mp` shows the next best Magical Power to get. See [Magical Power](#magical-power).
- Everything can be changed: timing, movement, effects, text, sounds and position, for all drops, for one source or for one item.
- Only cosmetic. The mod reads your chat and inventory, and hides the messages of your own drops from your chat. You can show them again with **Your drop messages** on the General page. It never clicks, moves or writes in chat for you, and it collects nothing. The only thing it sends is a command (`/ahs`, `/bz` or `/recipe`), once, when you click an accessory in the Magical Power menu.

Feel free to share the mod if you enjoy it but i am personally not promoting it just a fun project.

## New in 1.0.6

- `/srng mp` shows the next best Magical Power to get, and whether buying, crafting, upgrading or recombobulating is cheaper. It also shows up next to your accessory bag and updates with every page.
- The Miscellaneous page says Horizontal and Vertical.
- Smite VII and the Ghoul pet are gone, because they do not drop anymore.

## New in 1.0.5

- The Phoenix pet plays the animation, as Special and as Very Special.
- The Paragon Shard shows its real look, not a nether star. So do the other shards, fragments and items that are not in the list.
- Shards you get from loot share are recognised.
- Rewards from Garden visitors play the animation, such as the Space Helmet.
- `/srng dyes year <number>` predicts which dyes Vincent boosts in that SkyBlock year.

## New in 1.0.4

- `/srng checklist` shows every item with how many you dropped.
- `/srng checklist unique` has a box to check for every item you have. It can also check them by itself.
- `/srng checklists` opens a small screen with a button for each one.
- `/calc <equation>` does maths, for example `/calc 1.5m * 3 + 20k`.
- The checklists and the item list are much faster, and checking an item reacts right away.

## Install

For Minecraft 26.3, go to [SkyblockRNGs-26.3](https://github.com/BroLikeFrFrFr/SkyblockRNGs-26.3).

You need Minecraft 26.2, [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer and [Fabric API](https://modrinth.com/mod/fabric-api) for the same version. [Mod Menu](https://modrinth.com/mod/modmenu) is optional and adds a settings button.

In Prism Launcher:

1. Choose **Add Instance**, pick version **26.2** and the mod loader **Fabric**, and press **OK**.
2. Select the instance, choose **Edit**, then **Mods**.
3. Choose **Download mods**, search for **Fabric API** and install it.
4. Choose **Add file** and pick `SkyblockRNGs-1.0.6+26.2.jar`.
5. Start the game, join any world and type `/srng test warden_heart`.

## Commands

`/skyblockrngs`, `/srng`, `/sbrng`, `/srngs` and `/snrg` all do the same. Tab completes everything. These commands are not sent to the server.

| Command | What it does |
| --- | --- |
| `/srng` | Opens the menu |
| `/srng items` | Shows every item with its picture. Click one to play it |
| `/srng checklist` | Shows how many of every item you dropped |
| `/srng checklist unique` | Lets you check off the items you have |
| `/srng checklists` | Two buttons, one for each checklist |
| `/srng mp` | Shows the next best Magical Power to get, and what comes after that |
| `/srng dyes year <number>` | Shows which dyes Vincent boosts in that SkyBlock year, from 489 to 9999. Without a number it shows this year |
| `/srng test <item>` | Previews a drop, for example `chimera` or `mythological_dye` |
| `/srng test random`, `random dye`, `random slayer` | Previews a random drop |
| `/srng test all`, `enabled`, `favourites`, `dyes`, `slayer`, `pets`, `books` | Previews a list |
| `/srng test blaze`, `diana`, `mining`, `fishing`, ... | Previews the drops of one source |
| `/srng test stop`, `pause`, `resume`, `skip`, `previous`, `restart` | Controls a list |
| `/srng test lootshare <item>`, `meter <item>` | Previews a loot share or RNG Meter drop |
| `/srng test doubled <item>`, `deleted <item>` | Previews what the High Class Archfiend Helmet does |
| `/srng test preset <name>`, `sound <id>` | Previews a preset or a sound |
| `/srng enable`, `disable`, `favourite`, `unfavourite <item>` | Changes one item |
| `/srng list`, `list dyes`, `list enabled`, `list disabled` | Lists items |
| `/srng preset list`, `apply <name>`, `save <name>` | Works with presets |
| `/srng guis` | Moves everything around on the screen |
| `/srng history`, `stats` | Shows your drops |
| `/srng toggle`, `reload`, `version`, `help` | |
| `/srng debug` | Shows what was detected last, and why it was shown or hidden |
| `/srng debug simulate <message>` | Reads a message as if the server had sent it. Write colours as `&6` |
| `/calc <equation>` | Does maths: `+ - * / ^`, brackets, percent, `sqrt`, and numbers like `20k`, `1.5m` or `2b` |

Previews say **TEST** at the top of the screen and do not count as drops.

Two keys, for opening the menu and skipping a reveal, can be set under Options, Controls. They have no key by default.

## Settings

Which drops you see is decided in this order:

1. An item you turned on or off yourself stays that way.
2. Favourites are always shown, unless you switch that off.
3. The dyes that are sold in shops (Bingo Blue, Chocolate, Pure White and Pure Black) are off until you turn them on.
4. Drops worth less than the minimum value, 15M coins by default, play no animation, but are still added to the history. When no price is known, only the most wanted items are shown. 20 wanted items, such as the Mythological Dye, Minos Relic and Manti-core, ignore this limit.
5. Dyes are shown, unless you switch that off.
6. Then the mode and the rules on the Filters page apply. Items with a base chance of 5% or more, and items that are crafted or bought, never play an animation.

A Fossil Dye waits until you close the Fossil Excavator, so the menu does not cover it.

The mod sees by itself when you wear the High Class Archfiend Helmet. A drop that it doubles plays with how many you got behind its name, for example x2, or x4 for two doubled Shattered Lockets. A drop that it deletes plays nothing, unless you turn on **Show deleted drops** on the General page. Then it says DELETED.

A setting for one item wins over its source, which wins over the setting for all drops, which wins over the preset. The arrow next to a setting removes your change again.

Presets: Classic, Minimal, Legendary, Mythic, Cinematic, Compact and Dye. You can save as many of your own as you like and share them as a code.

Your own sounds go into `config/skyblockrngs/sounds` as `.ogg` files. Press **Read sounds folder** on the Sounds page afterwards. Their volume goes up to 2, which is twice as loud as the file.

Cheaper drops play in 2.5 seconds instead of 3. When you change the timing yourself, your timing is used.

The menu has six styles: Midnight, Ocean, Slate, Sage, Mocha and the see-through Glass. Choose one under General, Interface.

The **Miscellaneous** page has two small displays, which `/srng guis` can move:

- **Item cooldowns:** sees which item you hold and counts down the seconds of its ability.
- **Ragnarock:** shows how much Strength you gained and how long it lasts.

## Checklists

Both have a search, categories and sub categories, and use the menu style you chose.

- `/srng checklist` counts every real drop the mod sees, also the ones that play no animation. Previews and drops that the High Class Archfiend Helmet deletes do not count. Unlike the history, which keeps your last 100 drops, it never forgets any.
- `/srng checklist unique` has a box for every item. Click an item to check it. With **Check automatically** at the bottom, the mod checks an item by itself when it sees you get it.

The mod can only count drops from after you installed it. When you update from an older version, the numbers start with the drops in your history.

## Magical Power

Open your accessory bag, and your next best Magical Power (the game calls it Accessory Power now) shows up next to it. It updates with every page you turn to. Look at every page once, then nothing is missing.

`/srng mp` opens the big menu. It lists everything you can get next, sorted by coins for each Magical Power, so the cheapest one is on top. Point at one to see:

- what it costs to buy, to craft or upgrade, and to recombobulate the one you have
- which of these is better right now, and by how much
- what the recipe needs

Clicks work here and next to the bag:

- **Left click** searches for the accessory in the Auction House (`/ahs`)
- **Right click** opens the Bazaar for the ingredient you need the most of, or for a Recombobulator (`/bz`)
- **Middle click** shows its recipe (`/recipe`)

What nobody sells comes last, with where to get it. The **Soulbound** tab has every soulbound accessory that you still need.

On the Miscellaneous page you can put the one next to the bag on the left, on the right, or turn it off. When it is off, the big menu opens after you looked at every page.
## Prices and chances

The mod downloads three public price lists every 15 minutes: Hypixel's Bazaar, the lowest BINs from lb.tricked.pro and recent sales from sky.coflnet.com. Nothing about you is sent, but these sites see your internet address like any site you visit. You can turn it off under Advanced, Prices.

- **Bazaar items:** the sell offer price, but at most a quarter more than buyers pay right now.
- **Auction items:** the lowest BIN, but at most a tenth above and a fifth below what the item really sold for lately.

A list from 23 December 2026 is built in. It only decides which drops are cheap while no live price is known.

**About the drop chances:** the chance shown under an item in the list is the best possible base chance. Many items also drop from other mobs or have tiers with a lower chance (like perwinkle dye). Click the item to see all of them, and put in your Magic Find and dye chance items to see your real chance. Every item keeps its own Magic Find, and a real drop fills it in for you. Only the dye chance items are the same for every dye. The preview and `/srng test` use those numbers too. When you get a drop, the animation adds your Magic Find if the drop message shows it, and uses the chance of the mob you killed or the chest you opened if the mod recognises it. If it does not, it shows the best one.

The chances come from the Hypixel SkyBlock Wiki, checked on 25 December 2026. Items that are not a random drop say so instead.

All settings are in `config/skyblockrngs`. Damaged files are copied to `backups` and replaced by the defaults.

## Textures

SkyBlock items get their looks in one of two ways, and the mod uses the same sources:

1. **Hypixel's SkyBlock resource pack.** When it is loaded, items with their own model in it use that model.
2. **Player heads.** 124 items are heads. Their textures are loaded from Mojang's texture server, as on Hypixel.

Without the resource pack, about 30 newer items that only exist in that pack are shown as a similar vanilla item. When the drop was found in your inventory, the real item is always used.

## Known limitations

Drop detection has been tested with simulated messages, but not yet on the live Hypixel server.

## Credits

Item data comes from the [Hypixel API](https://api.hypixel.net) and the [NotEnoughUpdates item repository](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) (MIT). Drop chances and dye information come from the [Hypixel SkyBlock Wiki](https://hypixelskyblock.minecraft.wiki). The effect pictures were made for this mod. See [THIRD_PARTY.md](THIRD_PARTY.md) for the licences.

## Licence

[MIT](LICENSE). You can use, change and share the code as long as you keep the copyright notice. The parts in [THIRD_PARTY.md](THIRD_PARTY.md) keep their own licences.
