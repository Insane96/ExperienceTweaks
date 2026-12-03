# 2.0.1.0-beta
* Ported 1.1.6.0 and 1.1.6.1 changes from 1.21.1
* Requires InsaneLib 3.1.0.0-beta or newer
* The config is now a SERVER config (`experiencetweaks-server.toml`), synced to clients, so the client always uses the server's values (e.g. XP needed per level, anvil "Too Expensive" cap). **Settings in the old `experiencetweaks-common.toml` must be copied over manually**
  * Amethyst Repair is now its own feature and stays in the COMMON config (`experiencetweaks-common.toml`), as the data pack is enabled before the SERVER config is loaded

# 2.0.0.0-beta
* Ported to Minecraft 26.1.2
* EMI integration temporarily disabled (EMI is not yet available for 26.1.2)
* Copper equipment better repair now targets vanilla copper tools and armor (previously Insane's Survival Overhaul's), also in the Amethyst Repair data pack
* Added Spears better repair (0.75 materials for a full repair, as spears are crafted with 1 material)
  * Metal spears can also be repaired with the Amethyst Repair data pack
* Added Mace (0.75 Breeze Rods), Elytra (3 Phantom Membranes) and Wolf Armor (4.5 Armadillo Scutes) better repair
* Fixed Turtle Shell better repair not working (wrong Turtle Scute ID)
* Chainmail armor better repair now uses Iron Chains (renamed from Chain)
