# Inventory Sort (Fabric, Minecraft 26.3)

Lightweight client-side inventory tools, in the spirit of Inventory Profiles Next. No rendering hooks, no mixins,
nothing running per frame. It only acts when you press a button or key.

Open your inventory or a chest, barrel, ender chest or shulker box and use the buttons beside the panel.

| Button | Key | What it does |
|---|---|---|
| Sort Chest | R | Merges partial stacks, then sorts the open container |
| Sort Inv | R (no container open) | Same for your main inventory |
| Sort: Name / Type / Count | | Cycles the sort order. Name is A-Z by item id. Type puts tools, weapons and armor first, then food, blocks and the rest. Count puts the items you have most of first |
| Move Match | M | Moves every stack in your inventory whose item is already in the container |
| Put All | | Moves your whole main inventory into the container |
| Take All | | Moves everything in the container into your inventory |
| Hub | K | Opens the settings hub described below |
| Auto-refill (in the hub) | | When the stack in your selected hotbar slot runs out (or a tool breaks), pulls the same item from your inventory |

The hotbar and bundles are never moved by sorting or Put All. No buttons in the creative inventory.
## Hub

Press **K** (in game or inside an inventory) or click the **Hub** button beside the panel. The hub has:

- Sort order (Name / Type / Count)
- **Sort inventory now**
- Auto-refill ON/OFF
- Buttons ON/OFF: hides the buttons beside inventories (only the small Hub button stays). The keys still work
- Click-to-rebind for the sort key, the move matching key and the hub key

Binds also show up under Controls, in the Inventory category. Settings are saved in `config/invsort.properties`.

Everything uses normal click packets, so it works on servers the same as clicking by hand.
Some servers do not allow automated clicking, so check the rules first.

Build: Java 25 + Gradle 9.7+ -> `gradle build` -> jar in `build/libs/`.
Needs Fabric Loader 0.19.5+ and Fabric API 0.161.0+26.3.
