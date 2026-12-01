Project MMO: Skill Books

Adds a customizable skill book item that grants XP or levels in Project MMO skills, or sets a skill to a level.

The creative tab has XP and level books for the common PMMO skills. Modpacks make their own books by setting the
item's "pmmo_skill_books:skill_grant_data" component. Books with more than one skill let the player choose which
skill to improve.

  skills             list of PMMO skill ids, e.g. ["mining"] or ["mining", "combat"]
  application_type   "xp", "level" or "set"
  application_value  amount, above 0
  experience_cost    vanilla XP levels paid on use (optional, 0 = free)
  texture_type       "skillbook" (default) or "insignia"
  rank               "plain" (default), "iron", "gold", "emerald" or "diamond"
  color              a named color (teal, orange, light_purple, white, green, red, blue, yellow, light_green,
                     black, pink, purple, light_blue) or any hex like "#c77dff". Default blue.
  name               translation key for the item name (optional)

A book that is missing skills, has an unknown application type, or a value of 0 still exists, and tells the player
what's wrong when they try to use it.

Commands:
  /give @p pmmo_skill_books:skill_grant[pmmo_skill_books:skill_grant_data={skills:["mining"],application_type:"xp",application_value:1000L,rank:"gold",color:"#c77dff"}]

Datapacks (1.21.1 folder names are singular: recipe/, loot_table/):
  Crafting recipes: the result takes components.
    "result": { "id": "pmmo_skill_books:skill_grant",
                "components": { "pmmo_skill_books:skill_grant_data":
                  { "skills": ["mining"], "application_type": "xp", "application_value": 5000 } } }

  Loot tables: the vanilla "minecraft:set_components" function with the same component.
    { "type": "minecraft:item", "name": "pmmo_skill_books:skill_grant",
      "functions": [{ "function": "minecraft:set_components", "components": {
        "pmmo_skill_books:skill_grant_data": { "skills": ["combat"], "application_type": "level", "application_value": 1 } } }] }

  Adding to existing loot (chests, mob drops, blocks) without replacing the table: put the book in its own loot table,
  then add that table with NeoForge's "neoforge:add_table" loot modifier.
    data/<pack>/loot_modifiers/dungeon_books.json
      { "type": "neoforge:add_table",
        "conditions": [
          { "condition": "neoforge:loot_table_id", "loot_table_id": "minecraft:chests/simple_dungeon" },
          { "condition": "minecraft:random_chance", "chance": 0.25 } ],
        "table": "<pack>:books/dungeon_books" }
    data/neoforge/loot_modifiers/global_loot_modifiers.json
      { "replace": false, "entries": ["<pack>:dungeon_books"] }

Requires Project MMO.
