# 3.0.0 (Minecraft 1.21.1, NeoForge)

Existing books and insignias keep working. Clients and servers both need this version.

## New
- **Any color.** Every book and insignia, at every rank, can be any color: one of the 13 named colors or a hex color like `"#c77dff"`. Textures are redrawn as a base plus a tinted overlay, so there are no more missing color/rank combinations.
- **Any number of skills.** An item can offer as many skills as you like. With more than 4, the picker scrolls (mouse wheel or a draggable scrollbar) and shows the top of the next card so players can tell there's more.
- **Simpler item data.** Only `skills`, `application_type` and `application_value` are required; everything else has a default.
- **Datapacks.** Recipes, loot tables, and adding books to existing loot (dungeon chests, mob drops, blocks) with NeoForge's `neoforge:add_table` loot modifier. Examples are on the mod page.
- Level books in the creative tab have their own names ("Mining Level Book").
- Project MMO is now a declared dependency, so a missing PMMO gives a clear error at startup.

## Fixed
- Skill names showed as raw keys on dedicated servers (`+1000 pmmo.mining XP`). They now show translated, in each player's own language.
- Books were used up on a skill already at max level. They're now refused and kept.
- Books were used up when nothing happened (for example when another mod blocked the XP). They're now kept.
- A level or set book with a huge value could freeze the server. Amounts are capped at the skill's max level, and never past level 1,000,000.
- An XP book with an extreme value could reset the skill to level 0. Fixed.
- A set book used at the skill's current level is refused and kept.
- Multi-skill books could skip the reading time with a modified client. The server now checks the book was actually read and is still in hand.
- Using a book also tried to use the item in the other hand, even when the book was refused.
- Books with more than 4 skills drew their extra choices off the bottom of the picker.
- On computers set to Turkish, insignias and some ranks and colors showed the wrong texture.
- Unknown colors showed the wrong texture; they now fall back to blue.
- The "not enough levels" message now says "1 level" instead of "1 levels".
- The mod now only loads on Minecraft 1.21.1, instead of crashing on newer versions.

## For addon developers (breaking)
- `SkillGrantEvent.getApplicationType()` returns the `ApplicationType` enum (was `String`), and `getApplicationValue()` returns `long` (was `Long`): the amount actually granted, after capping. Cancelling `SkillGrantEvent.Pre` keeps the book and the player's XP levels.
