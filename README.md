# Kaleidoscope Cuisine

An immersive culinary addon for **Kaleidoscope Cookery** (Minecraft **1.21.1**, **NeoForge**) inspired by *Cuisine* and *Dungeon Meshi*.

- **CurseForge:** [Link](https://www.curseforge.com/minecraft/mc-mods/kaleidoscope-cuisine)
- **Modrinth:** *Maybe one day..*
- **Required Dependency:** [Kaleidoscope Cookery](https://www.curseforge.com/minecraft/mc-mods/kaleidoscope-cookery)
- **Recommended:** [JEI (Just Enough Items)](https://curseforge.com)

---

## Features Overview

- **Universal Cutting Board:** Slice any vanilla or modded food into 6 cut shapes (*chunks, strips, slices, julienne, diced, minced*) or chop tree leaves into fresh **Chopped Herbs**.
- **Per-Ingredient Real-Time Cooking:** Track individual ingredient doneness in woks, pots, and cauldrons—flip with a spatula, simmer under a lid, or superheat your wok until red-hot.
- **Hidden Food Synergies:** Discover fixed, deterministic buffs across vanilla and modded foods, and double effect durations with ground cinnamon from the **Spicemill**.
- **Basin & "Breeze" Dispenser:** Press juices and render cooking fat/salt in the **Basin**, or brew smoothies, sodas, cocktails, slush bowls, milkshakes, popsicles, and 3-scoop ice cream cones in **"Breeze"**.
- **Waffles, Sauces & Preserves:** Bake waffles on the **Port-Grill**, spread jam on the cutting board, whisk sauces (*Beurre Monté, Demi-Glace, Vegetable Sauce*), and age **Glass Jars** in dark cellars.
- **Player Brands:** Register custom restaurant brands with colors and emblems at the **Commissioner's Table**.

---

## Datapack Guide (For Modpack Authors)

Modpack creators can customize ingredient colors, effects, and blacklists via standard Minecraft datapacks without any Java code.

### 1. Custom Ingredient Modifiers (`ingredient_modifiers`)
Create a JSON file at:
`data/<your_namespace>/ingredient_modifiers/<file_name>.json`

You can target **exact items**, **item tags**, or **registry ID keywords** (resolved in priority order: `items` → `tags` → `keywords`). If `raw_color` and `cooked_color` are omitted, colors are automatically sampled from the item's sprite.

```json
{
  "modifiers": [
    {
      "items": ["minecraft:golden_apple"],
      "raw_color": "#E8C547",
      "cooked_color": "#C99E28",
      "effects": [
        { "effect": "minecraft:regeneration", "duration": 300, "amplifier": 0 },
        { "effect": "minecraft:absorption", "duration": 160, "amplifier": 0 }
      ]
    },
    {
      "keywords": ["mango", "papaya"],
      "effects": [
        { "effect": "minecraft:luck", "duration": 340, "amplifier": 0 },
        { "effect": "kaleidoscope_cuisine:refreshment", "duration": 180, "amplifier": 0 }
      ]
    }
  ]
}
```

### 2. Ingredient Blacklist
To prevent specific items from being cut on the cutting board or cooked in vessels, add them to the item tag:
`data/kaleidoscope_cuisine/tags/item/ingredient_blacklist.json`

```json
{
  "replace": false,
  "values": [
    "minecraft:leather"
  ]
}
```
### 3. Ingredient Modifiers & Built-in Keyword Database (`default_keywords.json`)

Out of the box, **Kaleidoscope Cuisine** ships with `default_keywords.json`—a built-in database covering **320+ ingredient categories** across vanilla and popular food/creature mods. Instead of requiring manual patches for every mod, the system scans an item's Registry ID for matching keywords and automatically assigns deterministic buffs:
- **Primary & Secondary Effects:** The first listed effect acts as the ingredient's primary buff, while the second serves as its secondary synergy buff.
- **Delicacy Flag (`"elegant": true`):** An optional boolean used to mark rare delicacies, aged cheeses, exotic spices, or trophy meats. Elegant ingredients subtly boost dish quality potential without affecting standard items when omitted.
- **Override Priority (`items` → `tags` → `keywords`):** Modpack authors can override or expand any built-in keyword entry by placing a custom JSON file at `data/<your_namespace>/ingredient_modifiers/<file_name>.json` targeting exact item IDs or item tags.

```json
{
  "modifiers": [
    {
      "keywords": ["venison", "truffle", "wagyu"],
      "elegant": true,
      "effects": [
        { "effect": "minecraft:luck", "duration": 180, "amplifier": 0 },
        { "effect": "minecraft:speed", "duration": 180, "amplifier": 0 }
      ]
    }
  ]
}
```

### 4. Forced Cutting Rules (`chop_modifier.json`)

To prevent odd slicing results (such as cutting bones into "slices"), you can force specific items or item tags to always yield a set cut shape (`chunks`, `strips`, `slices`, `julienne`, `diced`, or `minced`) on the Cutting Board via `data/<your_namespace>/chop_modifier.json`:

```json
{
  "entries": [
    { "items": ["minecraft:bone"], "shape": "minced" },
    { "tags": ["c:bones"], "shape": "minced" }
  ]
}
```

---

## Bug Reports & Contributions
- Found a bug or crash? Please open an **Issue** and attach your `latest.log` or `crash-report` along with your mod list.
- Pull requests for new language translations and compatibility fixes are always welcome!
