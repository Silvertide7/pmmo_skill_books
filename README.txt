Project MMO: Skill Books

Adds a customizable skill book item that grants XP or levels in Project MMO skills, or sets a skill to a level.

The creative tab has XP and level books for the common PMMO skills. Modpacks make their own books by setting the
item's NBT under the "pmmo_skill_books" tag. Books with more than one skill let the player choose which skill to improve.

  skills             list of PMMO skill ids, e.g. ["mining"] or ["mining", "combat"]
  application_type   "xp", "level" or "set"
  application_value  amount, above 0
  experience_cost    vanilla XP levels paid on use (optional, 0 = free)
  texture_type       "skillbook" (default) or "insignia"
  rank               "plain" (default), "iron", "gold", "emerald" or "diamond"
  color              a named color (teal, orange, light_purple, white, green, red, blue, yellow, light_green,
                     black, pink, purple, light_blue) or any hex like "#c77dff". Default blue.
  name               translation key for the item name (optional)

Commands:
  /give @p pmmo_skill_books:skill_grant{pmmo_skill_books:{skills:["mining"],application_type:"xp",application_value:1000L,rank:"gold",color:"#c77dff"}}

Datapacks:
  Crafting recipes: Forge lets a shaped or shapeless recipe's result carry NBT.
    "result": { "item": "pmmo_skill_books:skill_grant",
                "nbt": "{pmmo_skill_books:{skills:[\"mining\"],application_type:\"xp\",application_value:5000L}}" }

  Loot tables: use the vanilla "minecraft:set_nbt" function with the same NBT.

  Adding to existing loot (chests, mob drops, blocks) without replacing the table: a global loot modifier.
    data/<pack>/loot_modifiers/dungeon_mining_book.json
      { "type": "pmmo_skill_books:add_skill_grant",
        "conditions": [
          { "condition": "forge:loot_table_id", "loot_table_id": "minecraft:chests/simple_dungeon" },
          { "condition": "minecraft:random_chance", "chance": 0.25 } ],
        "skill_grant": { "skills": ["mining"], "application_type": "xp", "application_value": 5000, "rank": "gold" } }
    data/forge/loot_modifiers/global_loot_modifiers.json
      { "replace": false, "entries": ["<pack>:dungeon_mining_book"] }
  "skill_grant" takes the same keys as the NBT above, as plain JSON. An invalid book is reported in the log when the
  datapack loads.

Requires Project MMO.
