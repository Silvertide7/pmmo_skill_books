# PMMO: Skill Books

Minecraft mod (NeoForge 1.21.1) that adds a single data-driven "skill grant" item which gives Project MMO (PMMO) XP or levels when used. Mod id `pmmo_skill_books`, package `net.silvertide.pmmo_skill_books`.

`claude_reference/spec.md` is the functional spec shared by every branch (what the mod does, and what differs per version). Keep it current when behaviour changes.

## Build / run

- `./gradlew build` → jar in `build/libs/`. Java 21, NeoForge ModDevGradle, Parchment mappings (`gradle.properties`).
- `./gradlew runClient` / `runServer` / `runData` (run dir: `run/`).
- No committed tests. `./gradlew runGameTestServer` boots a server without the EULA and runs `@GameTestHolder` tests, so it's the quickest way to check behaviour in a real game (datapack loading, codecs, granting on a `FakePlayer`). A game test needs a structure template; a 1×1×1 `empty.nbt` under `src/generated/resources/data/pmmo_skill_books/structure/` works and that folder is git-ignored. Don't use `GameTestHelper.makeMockServerPlayerInLevel` with PMMO installed: PMMO's login handler sends a packet the mock connection rejects.
- PMMO is pulled from CurseMaven: `curse.maven:pmmo-353935:<fileId>` (`project_mmo_version` in `gradle.properties`); the `neoforge.mods.toml` template requires the version it was checked against. `SkillGranter.getMaxLevel` reads PMMO's skill config because `APIUtils` has no max level getter; recheck it after a bump.

## Branches

Each Minecraft/loader target lives on its own branch: `main` (1.21.1 NeoForge, this one), `1.20.1-Forge`, `1.20.1-NeoForge`, `1.20.2`. Features are usually built on one branch and ported to the others by hand, so API differences matter (e.g. 1.20.1 stores data in stack NBT; this branch uses a data component).

## Layout

| package | what lives there |
|---|---|
| `data/` | `SkillGrantData` (the data component: codec, appearance, validation), `SkillGrant` (what a valid item grants), `Color` and the other enums |
| `items/` | `SkillGrantItem`: item behaviour only (use, read time, tooltip, name) |
| `grant/` | `SkillGranter` (checks, PMMO call, costs, events), `PendingSkillChoices` (multi-skill items awaiting a pick), `GrantMessages` (all player-facing text and styles) |
| `gui/` | `SkillGrantScreen`, the skill picker |
| `client/` | client-only code: `ClientModEvents` (model property, tint), `ClientHooks` (called from common code), `SkillGrantModelProperty` (model selection) |
| `network/` | `PacketHandler` registers payloads. `SB_` packets go to the server, `CB_` packets to the client; send with NeoForge's `PacketDistributor` |
| `events/` | `SkillGrantEvent` (public API for other mods) |
| `registry/` | data component, item and creative tab registration |

Common code must never load `client/` or `gui/` classes on a dedicated server: call `ClientHooks` only from code that runs on the client (`level.isClientSide()`, or a client-bound payload handler).

## The item data

There's one item, `skill_grant`. Every book or insignia variant is the same item with a different `pmmo_skill_books:skill_grant_data` component. These keys are the modpack-facing format, so never rename them:

| key | type | meaning (`SkillGrantData` field) | default |
|---|---|---|---|
| `name` | string | translation key for the item name (`nameKey`) | `""` |
| `skills` | list<string> | PMMO skill ids. 1 skill applies directly; 2+ opens the picker | `[]` (invalid) |
| `application_type` | string | `xp`, `level`, or `set`, any case; kept as written | `""` (invalid) |
| `application_value` | long | amount; must be > 0 | `0` (invalid) |
| `experience_cost` | int | vanilla XP levels paid on use (`xpLevelCost`); ≤ 0 means free | `0` |
| `texture_type` | string | `skillbook` or `insignia` | `skillbook` |
| `rank` | string | `plain`, `iron`, `gold`, `emerald`, `diamond` | `plain` |
| `color` | string | a `data/Color` name or `#rrggbb`. Stored in the record as an RGB int; a name's RGB depends on `texture_type` | `blue` |

`SkillGrantData.CODEC` must accept everything older versions wrote: if a component fails to decode, Minecraft drops the whole item. So every key is optional with a default, unknown texture types, ranks and colors fall back, and the codec always writes every key (older versions require them all). Validation happens at use: `grant()` returns a `SkillGrant` only with at least one skill, a known application type, and a value > 0; `describeProblem()` says which check failed. Texture type, rank and color are parsed once when the component loads, so the per-frame model property and tint only read fields. Names compare with `equalsIgnoreCase` (locale-safe; `toUpperCase()` breaks on Turkish systems).

## Use flow

1. `SkillGrantItem.use` asks `SkillGranter.findReadProblem` on both sides and starts a 50-tick bow-style "read".
2. `SkillGrantItem.finishUsingItem` runs on the server, then on the reader's client when the server says reading finished:
   - one skill → server calls `SkillGranter.grant`.
   - several skills → server records the item in `PendingSkillChoices`; the client opens `SkillGrantScreen` (any number of skills: 4 cards visible plus the top 5px of the next, with a scroll wheel and a draggable scrollbar in the left margin when there are more; the tooltip names 3 and counts the rest past 4). Confirm sends `SB_GrantSkill`, which carries only the picked skill. The server takes the recorded item (it must still be in a hand), checks the skill is on it, grants it, and on success replies with `CB_CloseSkillGrantScreen`. A pick without a finished read is rejected, so the read time can't be skipped.
3. `SkillGranter.grant` checks the XP level cost and the skill's max level (PMMO keeps adding raw XP and levels past max, so this check is ours), caps LEVEL/SET amounts at the max (and XP just below where PMMO's `xp + amount` would overflow and reset the skill), refuses a SET to the current level, posts the cancelable `SkillGrantEvent.Pre` on `NeoForge.EVENT_BUS`, then calls PMMO's `APIUtils.addXp` / `addLevel` / `setLevel`. If the player's PMMO progress (level and XP of every skill, copied as values because PMMO mutates its `Experience` objects in place) didn't change, usually because another mod cancelled PMMO's `XpEvent`, the item is **not** consumed. Otherwise it consumes the item and XP levels (skipped in creative) and posts `SkillGrantEvent.Post` with the amount actually granted.
   - PMMO 2.6's default max level is `Integer.MAX_VALUE` and it raises levels one step at a time, so `HIGHEST_GRANTABLE_LEVEL` (1,000,000) acts as the max when PMMO's is higher. Without it a huge level book froze the server thread for over a minute.

Networking: bump `PacketHandler.PROTOCOL_VERSION` whenever a packet or the component's network format changes; mismatched versions refuse to connect.

## Textures

Item models can't read item data, so `client/SkillGrantModelProperty` turns it into a float predicate `pmmo_skill_books:configuration`:

`(insignia ? 100 : 0) + rank (plain 0, iron 20, gold 40, emerald 60, diamond 80)`

`models/item/skill_grant.json` maps those 10 values to `skill_book_<rank>` / `insignia_<rank>`. Minecraft picks the **last** override whose value is ≤ the property, so overrides must stay sorted ascending.

The color isn't in the model. Every model is `layer0` = a greyscale overlay (`skill_book_overlay`, `insignia_<rank>_overlay`) and `layer1` = an untinted base (`skill_book_<rank>`, `insignia_<rank>_base`). `ClientModEvents.onRegisterItemColors` multiplies tint index 0 (layer0) by the item's color; items without data are tinted as blue books. 1.21.1 reads alpha from the tint, so the color goes through `FastColor.ARGB32.opaque`. The base is layer1 so it draws over the overlay where they overlap (books share one overlay that the rank bases partly cover). Tinting only darkens, so overlays keep their brightest tone at or near 255.

`data/Color` maps the 13 names to hex values fitted to the old pre-colored art. Blue, green, black and purple have a separate book hex (`rgb(TextureType)`) because the old books were darker than the old insignias. Changing these values changes how existing modpack items look.

## Creative tab

`registry/TabRegistry` builds the tab from `DEFAULT_SKILLS`: for each skill, 4 blue XP books (1k/5k/10k/20k) and 4 black level books (1/3/5/10). Item names use `pmmo_skill_books.<rank>.<skill>` (XP books) and `pmmo_skill_books.level.<rank>.<skill>` (level books) lang keys in `lang/en_us.json`, so a new skill needs those 8 keys too. Keep the XP-book keys stable: modpack data may reference them.

Modpacks create other variants with the component: `/give` (`skill_grant[pmmo_skill_books:skill_grant_data={...}]`), recipe results (`components`), loot tables (`minecraft:set_components`), and NeoForge's `neoforge:add_table` loot modifier to add a book table to existing loot. No code of ours is involved; README.txt has examples. There's no config file.

## Conventions and gotchas

- All player-facing text goes through `GrantMessages` or a `Component.translatable` with a key in `en_us.json`. Send skill names as components (`GrantMessages.skillName`, PMMO's `pmmo.<skill>` keys), never as server-resolved strings, so they translate on the client.
- `SB_GrantSkill`'s "no item in hand" message uses the singular `pmmo_skill_book.network.no_item_in_hand` key; it matches `en_us.json`.
- `SkillGrantEvent` is public API for other mods: changing its getters is a breaking change.
- Keep comments to the minimum: only where the code alone would look wrong or confusing (a workaround, a compatibility rule, a non-obvious why). No comments that restate a name or signature, and no `ponytail:` comments.
