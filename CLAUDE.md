# PMMO: Skill Books

Minecraft mod (Forge 1.20.1) that adds a single data-driven "skill grant" item which gives Project MMO (PMMO) XP or levels when used. Mod id `pmmo_skill_books`, package `net.silvertide.pmmo_skill_books`.

## Build / run

- `./gradlew build` → jar in `build/libs/`. Java 17, ForgeGradle, Parchment mappings (`gradle.properties`).
- `./gradlew runClient` / `runServer` / `runData` (run dirs: `run/`, `run-data/`).
- No tests. Verify changes in a dev client.
- PMMO is pulled from CurseMaven: `curse.maven:pmmo-353935:<fileId>` in `build.gradle`. Bump the file id to change the PMMO version. `SkillGranter.getMaxLevel` reads PMMO internals (`SkillsConfig.SKILLS`) because `APIUtils` has no max level getter; recheck it after a bump.

## Branches

Each Minecraft/loader target lives on its own branch: `1.20.1-Forge` (this one), `1.20.1-NeoForge`, `1.20.2`, `main` (1.21.1). Features are usually built on one branch and ported to the others by hand, so API differences matter (e.g. this branch stores data in stack NBT; 1.21.1 uses data components).

## Layout

| package | what lives there |
|---|---|
| `data/` | `SkillGrantData` (the item's NBT: read, validate, write) and the enums it uses |
| `items/` | `SkillGrantItem`: item behaviour only (use, read time, tooltip, name) |
| `grant/` | `SkillGranter` (checks, PMMO call, costs, events), `PendingSkillChoices` (multi-skill books awaiting a pick), `GrantMessages` (all player-facing text and styles) |
| `gui/` | `SkillGrantScreen`, the skill picker |
| `client/` | client-only code: `ClientModEvents` (setup), `ClientHooks` (called from common code via `DistExecutor`), `SkillGrantModelProperty` (texture selection) |
| `network/` | `PacketHandler` channel. `SB_` packets go to the server, `CB_` packets to the client |
| `events/` | `CommonModEvents` (setup), `custom/SkillGrantEvent` (public API for other mods) |
| `registry/` | item, creative tab and loot modifier registration |
| `loot/` | `AddSkillGrantModifier`: global loot modifier `pmmo_skill_books:add_skill_grant` so datapacks can add books to existing loot |

Common code must never touch `client/` or `gui/` classes directly; go through `ClientHooks` with `DistExecutor`, or a dedicated server crashes.

## The item's NBT

There's one item, `skill_grant`. Every book or insignia variant is the same item with different NBT under the `pmmo_skill_books` compound tag. These keys are the modpack-facing format, so never rename them:

| key | type | meaning (`SkillGrantData` field) |
|---|---|---|
| `name` | string | translation key for the item name (`nameKey`) |
| `skills` | list<string> | PMMO skill ids. 1 skill applies directly; 2+ opens the picker |
| `application_type` | string | `xp`, `level`, or `set` |
| `application_value` | long | amount; must be > 0 |
| `experience_cost` | int | vanilla XP levels paid on use (`xpLevelCost`); ≤ 0 means free |
| `texture_type` | string | `skillbook` (default) or `insignia` |
| `rank` | string | `plain` (default), `iron`, `gold`, `emerald`, `diamond` |
| `color` | string | a `data/Color` name or `#rrggbb`, default `blue`. Stored in the record as an RGB int; a name's RGB depends on `texture_type` |

Only `SkillGrantData` touches this NBT: `read` / `writeTo` work on a stack, `fromTag` / `toTag` on the inner compound (used by the loot modifier's codec). `read` parses strings into enums once (with `Locale.ROOT`) and returns empty unless there's at least one skill, a valid application type, and a value > 0. `describeInvalidData` says which check failed. Unknown texture type, rank, or color fall back to the defaults. `writeTo` writes a color's name when it matches a named color, else hex.

## Use flow

1. `SkillGrantItem.use` asks `SkillGranter.findReadProblem` on both sides and starts a 50-tick bow-style "read". A refused use still returns `consume`: the client tries the other hand unless the result consumes the action, so `fail` would go on to use the offhand item.
2. `SkillGrantItem.finishUsingItem` runs on the server, then on the client when the server says reading finished:
   - one skill → server calls `SkillGranter.grant`.
   - several skills → server records the book in `PendingSkillChoices`; the client opens `SkillGrantScreen` (any number of skills: 4 cards visible plus the top 5px of the next, with a scroll wheel and a draggable scrollbar in the left margin when there are more; the tooltip names 3 and counts the rest past 4). Confirm sends `SB_GrantSkill`, which carries only the picked skill. The server takes the recorded book (it must still be in a hand), checks the skill is on it, grants it, and on success replies with `CB_CloseSkillGrantScreen`. A pick without a finished read is rejected, so the read time can't be skipped.
3. `SkillGranter.grant` checks the XP level cost and the skill's max level (PMMO keeps adding raw XP past max, so this check is ours), caps LEVEL/SET amounts at the max (PMMO throws if `addLevel`/`setLevel` go past its level table), refuses a SET to the current level (PMMO's `setLevel` resets XP to the start of the level, erasing progress), posts the cancelable `SkillGrantEvent.Pre` on the Forge bus, then calls PMMO's `APIUtils.addXp` / `addLevel` / `setLevel`. If PMMO's raw XP map didn't change (usually another mod cancelled PMMO's `XpEvent`), the book is **not** consumed. Otherwise it consumes the item and XP levels (skipped in creative) and posts `SkillGrantEvent.Post` with the amount actually granted.

Networking: bump `PacketHandler.PROTOCOL_VERSION` whenever a packet's format changes; mismatched versions refuse to connect.

## Textures

Item models can't read NBT, so `client/SkillGrantModelProperty` turns the NBT into a float predicate `pmmo_skill_books:configuration`:

`(insignia ? 100 : 0) + rank (plain 0, iron 20, gold 40, emerald 60, diamond 80)`

`models/item/skill_grant.json` maps those 10 values to `skill_book_<rank>` / `insignia_<rank>`. Minecraft picks the **last** override whose value is ≤ the property, so overrides must stay sorted ascending.

The color isn't in the model. Every model is `layer0` = a greyscale overlay (`skill_book_overlay`, `insignia_<rank>_overlay`) and `layer1` = an untinted base (`skill_book_<rank>`, `insignia_<rank>_base`). `ClientModEvents.onRegisterItemColors` multiplies tint index 0 (layer0) by the NBT color; items without valid data are tinted as blue books. The base is layer1 so it draws over the overlay where they overlap (books share one overlay that the rank bases partly cover). Tinting only darkens, so overlays keep their brightest tone at or near 255.

`data/Color` maps the 13 names to hex values fitted to the old pre-colored art. Blue, green, black and purple have a separate book hex (`rgb(TextureType)`) because the old books were darker than the old insignias. Changing these values changes how existing modpack items look.

## Creative tab

`registry/TabRegistry` builds the tab from `DEFAULT_SKILLS`: for each skill, 4 blue XP books (1k/5k/10k/20k) and 4 black level books (1/3/5/10). Item names use `pmmo_skill_books.<rank>.<skill>` (XP books) and `pmmo_skill_books.level.<rank>.<skill>` (level books) lang keys in `lang/en_us.json`, so a new skill needs those 8 keys too. Keep the XP-book keys stable: modpack NBT may reference them.

Modpacks create other variants with custom NBT: `/give`, crafting recipe results (Forge reads `nbt` on shaped/shapeless results), loot tables (`set_nbt`), or the `add_skill_grant` loot modifier, whose `skill_grant` field is the NBT as plain JSON, validated when the datapack loads. README.txt has examples. There's no config file.

## Conventions and gotchas

- All player-facing text goes through `GrantMessages` or a `Component.translatable` with a key in `en_us.json`. Send skill names as components (`GrantMessages.skillName`, PMMO's `pmmo.<skill>` keys), never as server-resolved strings, so they translate on the client.
- `SB_GrantSkill`'s "no item in hand" message uses the singular `pmmo_skill_book.network.no_item_in_hand` key; it matches `en_us.json`.
- `SkillGrantEvent` is public API for other mods: changing its getters is a breaking change.
- Mark deliberate shortcuts with a `ponytail:` comment that names the limit and the upgrade path.
