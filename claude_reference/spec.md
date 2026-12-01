# PMMO: Skill Books — functional spec (from the 1.20.1 Forge work, for porting)

This describes **what** the mod does after the 1.20.1 Forge 3.0.0 work, not how 1.20.1 implements it. Each port
(1.21.1 NeoForge, 1.20.1 NeoForge, 1.20.2) should reach the same behaviour with that version's APIs. Section 9 lists
what's known to differ on 1.21.1.

Reference implementation: branch `1.20.1-Forge` (`git show 1.20.1-Forge:<path>`).

---

## 1. The item and its data

One item, `pmmo_skill_books:skill_grant`. Every book and insignia is that item with different data. The data is
modpack-facing: **key names and accepted values must never change**, and anything that loaded before must still load.

| key | type | meaning | default if missing |
|---|---|---|---|
| `name` | string | translation key for the item name; empty = "Skill Book" | `""` |
| `skills` | list of strings | PMMO skill ids. 1 skill = applies directly, 2+ = player picks | (invalid if empty) |
| `application_type` | string | `xp`, `level` or `set`, case-insensitive | (invalid if missing/unknown) |
| `application_value` | long | XP amount, levels to add, or level to set; must be > 0 | (invalid if ≤ 0) |
| `experience_cost` | int | vanilla XP levels paid on use; ≤ 0 = free | `0` |
| `texture_type` | string | `skillbook` or `insignia` | `skillbook` |
| `rank` | string | `plain`, `iron`, `gold`, `emerald`, `diamond` | `plain` |
| `color` | string | one of 13 names (below) **or** `#rrggbb` | `blue` |

Rules:
- **Valid** = at least one skill, a known application type, and a value > 0. Invalid items still exist and load; using
  one tells the player which check failed (no data / no skills / no application type / wrong application type / value
  ≤ 0), in that order.
- Unknown texture type, rank or color silently fall back to the default. Parsing is case-insensitive and
  locale-independent (`Locale.ROOT`; Turkish "i" must not break `insignia`, `iron`, `diamond`, `white`, `pink`,
  `light_*`).
- Hex colors: exactly `#` + 6 hex digits. Anything else (`#12345`, `#-12345`, `#+fffff`, `#gggggg`, `c77dff`) is not hex
  and falls through to name lookup, then blue.
- When the mod writes data, a color that equals a named color's value for that texture type is written as the name,
  otherwise as lowercase `#rrggbb`.

### Named colors (hex values fitted to the old pre-colored art)

| name | insignia | skill book |
|---|---|---|
| teal | `56AE99` | same |
| orange | `FF8A4B` | same |
| light_purple | `E7B6FF` | same |
| white | `E0E0E0` | same |
| green | `41B151` | `105E19` |
| red | `A52633` | same |
| blue | `2890FF` | `20448B` |
| yellow | `FFFF86` | same |
| light_green | `80FF94` | same |
| black | `272626` | `474747` |
| pink | `FF87FF` | same |
| purple | `A07CCD` | `70338D` |
| light_blue | `5EC0FF` | same |

The book column differs for the four colors that had old book art, because old books were darker than old insignias
(and the black book was grey). These are only valid for the shared textures (section 4); refit if the overlays change.

---

## 2. Using an item

1. **Start reading** (right-click, either hand). Refused, with an error message to the player, if the data is invalid or
   the player can't afford the XP level cost (creative ignores the cost). The check runs on **both** sides so the
   client starts the bow-style reading animation immediately. Refused or not, the use returns a *consumed* result: the
   client only stops trying the other hand when the result consumes the action, so FAIL would go on to use the offhand
   item. (1.20.1-Forge 3.0.0 still returns FAIL on refusal: port this fix back.)
   Read time: 50 ticks.
2. **Finish reading:**
   - **One skill:** the server grants it (section 3).
   - **Several skills:** the server remembers which book this player just finished reading; the client opens the skill
     picker (section 5). The picker only opens for the local player who read the book.
3. **Picking a skill** sends only the skill id to the server. The server:
   - rejects the pick if this player has no finished read pending (so read time can't be skipped), with the
     "couldn't find item in hand" message, and closes the picker;
   - requires the read book to still be in either hand (matched by item + data, not by object identity), and the skill
     to be on that book;
   - grants it; on success clears the pending read and tells the client to close the picker.
   - On failure the picker stays open (the player can pick another skill or close it).

## 3. Granting

In order; each refusal tells the player why and **keeps the book and XP levels**:

1. XP level cost still affordable (rechecked; the player may have spent levels while reading).
2. **Max level:** PMMO keeps adding raw XP past a skill's max level (only the reported level is capped), so XP and LEVEL
   books are refused when the skill is already at its max ("That skill is already at max level."). SET books skip this
   check.
3. **Cap the amount:** LEVEL amounts are capped at `max - current`, SET amounts at `max`. XP is only capped where
   PMMO's `xp + amount` would overflow a long (1.21.1: an overflowed, negative total makes PMMO step the skill down to 0).
4. **SET to the current level is refused** ("This would have no effect."). A SET may lower a skill on purpose, but
   capping must never be what lowers it: a capped SET that ends below the current level is refused too. It can't raise the level and would at best
   do nothing visible (on 1.20.1 PMMO it erased progress within the level).
5. Fire the cancelable **Pre** event. Cancelled → "grant cancelled" message.
6. Apply through PMMO (add XP / add levels / set level). Any exception from PMMO is caught, logged with
   player/skill/type/amount, and reported as "Something went wrong".
7. **No-change check:** if the player's PMMO XP data is unchanged afterwards (usually another mod cancelled PMMO's XP
   event), report "This would have no effect." Compare the player's whole PMMO XP data, not just this skill (skill
   groups spread XP over several skills).
8. Success: action-bar message with the effect (e.g. "+3 Mining Levels"), consume the book and the XP levels
   (creative keeps both), 30 enchant particles around the player, fire the **Post** event with the amount actually
   granted.

## 4. Textures

- Item models can't read item data, so one item property `pmmo_skill_books:configuration` picks the model:
  `(insignia ? 100 : 0) + rank (plain 0, iron 20, gold 40, emerald 60, diamond 80)`. 10 models:
  `skill_book_<rank>` and `insignia_<rank>`. Overrides sorted ascending (Minecraft picks the last one ≤ the value).
  Items with no data → value 0 → plain book. (1.21.1: appearance comes from the data even when the effect is invalid,
  since texture type/rank/color parse independently of it.)
- Every model is two layers: **layer0 = greyscale overlay, tinted** with the item's color; **layer1 = untinted base**
  drawn over it (books share one overlay `skill_book_overlay` that the rank bases partly cover; insignias have
  `insignia_<rank>_overlay` + `insignia_<rank>_base`). Same pattern as vanilla potions (liquid under bottle).
- The tint handler tints tint index 0 with the item's color; other indices untinted. Items without valid data (e.g. the
  creative tab icon) tint as a blue book.
- Any color works on any rank and type. No color/rank fallback tables remain.
- Tinting multiplies, so overlays keep their brightest tone at or near 255.

## 5. Skill picker screen

- Panel texture `textures/gui/gui_skill_grant.png` (206×137 panel; card and button sprites below it). Left page:
  "Choose a Skill" heading and the skill cards. Right page: "Effect" heading, a preview of the effect
  ("+3 Mining Levels", or "+3 Skill Levels" before a pick), Confirm and Close buttons.
- Cards: 82×18, list origin (17, 26) from the panel's top-left, 2px gap, sprite V 137 normal / 156 hovered /
  175 selected. Buttons: 38×9 at (108,109) Confirm and (150,109) Close, sprite V 194 normal / 204 hovered /
  214 pressed / 224 disabled. Text colors: heading black, normal `4F4231`, hovered black, pressed/selected `FCF5E5`,
  disabled `6A6969`.
- Buttons and cards activate on **press then release over the same thing** (moving off cancels), like vanilla buttons.
  Every press resets every button's pressed state, so a release lost outside the window can't leave one stuck.
  Confirm is disabled until a card is selected.
- **Any number of skills.** 4 full cards visible, plus the **top 5px of the next card** (clipped) as a hint that the
  list scrolls. The peeking card never highlights and can't be clicked.
- **Scrolling:** mouse wheel anywhere; plus a **scrollbar** when there are more than 4 skills:
  - 2px wide at x = 14..15 from the panel's left (against the page's left edge, 1px gap before the cards at x 17),
    track from y 26 down to the bottom of the peeking card (4 × 20 + 5 = 85px tall).
  - Colors: track `E1C88C`, thumb `9D9265`, thumb hovered/dragged `4F4231`.
  - Thumb height ∝ visible fraction (`85 × 4 / skillCount`), minimum 8px.
  - Click anywhere on the track jumps the thumb's middle to the mouse; drag moves it; release stops dragging. Hit area
    includes 1px left of the bar. Cards ignore the mouse while it's over the bar.
- The game doesn't pause. Transparent dark background (no blur on 1.21.1, kept as before).
- Selection survives scrolling the selected card out of view and back.

## 6. Text

- All player-facing text is translatable (keys in `en_us.json`). Skill names are sent as translatable components
  (`pmmo.<skill>`), never as server-resolved strings, so each player sees their own language.
- Tooltip: effect line (blue `35ACFF`), e.g. "+1000 Mining XP"; several skills: "[Mining, Combat, or Magic]";
  **more than 4 skills: first 3 then "or N more"** ("[Mining, Combat, Magic, or 9 more]"). XP level cost line (red
  `FF8D8D`), singular/plural.
- Error messages: red `FE7878`. Effect messages on success: action bar.
- Keys added by the 1.20.1 work: `message.no_effect`, `message.max_level` ("That skill is already at max level."),
  `message.grant_cancelled`, `message.skill_choice` ("[%1$s, or %2$s]"), `message.skill_choice_more`
  ("[%1$s, or %2$s more]"), `screen.grant_skill.skill_placeholder` ("Skill"), and 92 level-book names (below).
  Remove keys nothing uses.

## 7. Creative tab

For each of 23 default PMMO skills: 4 blue XP books (1k plain, 5k gold, 10k emerald, 20k diamond) and 4 black level
books (1 plain, 3 gold, 5 emerald, 10 diamond), free. XP books named by `pmmo_skill_books.<rank>.<skill>`
("Mining Skill Book" etc., **keep these keys stable**, modpacks may reference them); level books by the new
`pmmo_skill_books.level.<rank>.<skill>` ("Mining Level Book"). Icon: an item without data (blue plain book).

## 8. Integration

- **Public event** `SkillGrantEvent` (`Pre` cancelable, `Post` not), fired on the main game event bus:
  `getSkill()` String, `getApplicationType()` **`ApplicationType` enum**, `getApplicationValue()` **`long`**, the
  amount actually granted after capping. Cancelling Pre keeps the book and XP levels. (Breaking change from the old
  String/`Long` getters → major version bump.)
- **PMMO declared as a required dependency** in the mod metadata.
- **Datapacks** can: craft books (recipe result with the item data), put them in loot tables, and **add books to
  existing loot tables without replacing them**, with bad data reported as early as the platform allows. README shows
  all three.
- Networking: the pick packet carries only the skill id; the close packet carries nothing. Bump the protocol version
  whenever a packet format changes so mismatched client/server refuse to connect.
- No config file.

## 9. Code quality bar (applies to every port)

- Packages: `data/` (the item data + enums), `items/` (item behaviour only), `grant/` (granting, pending picks, all
  player-facing message helpers), `gui/` (screen), `client/` (client-only setup, hooks, model property, tint),
  `network/`, `events/` (public API), `registry/`.
- Common code never touches client classes directly (client hooks only; dedicated server must not crash).
- Self-commenting names; small focused classes; no dead code, commented-out code, or unused utilities; no
  swallowed exceptions; no reliance on another mod's internal networking.
- Comments only where the code alone would look wrong or confusing; no `ponytail:` comments.
- Per-frame paths (model property, tint) stay cheap.

---

## 10. 1.21.1 NeoForge differences (verified against neoforge 21.1.77, PMMO 2.6.26)

- **Item data is a data component** (`pmmo_skill_books:skill_grant_data`), not NBT. The component codec is what
  modpacks write and what saved worlds contain. A component that fails to decode makes the whole ItemStack fail to
  load (the item is lost), so the codec must accept everything the old codec accepted: same keys, same types.
  Missing optional keys get the defaults in section 1 (this only widens what loads). Validation stays at use time.
  Old codec had `texture_type` missing from `equals`/`hashCode`, which this fixes.
- **Tint colors need alpha** (`ItemRenderer` reads alpha from the tint): return `FastColor.ARGB32.opaque(rgb)`.
- **PMMO 2.6.26:**
  - `APIUtils.addXp/addLevel/setLevel` return `void`. Only `addXp` fires `XpEvent` (cancelable); `addLevel`/`setLevel` don't.
  - Max level: `Config.skills().get(skill).getMaxLevel()` (public config API; falls back to the server-wide max).
    `getLevel` returns `min(max, level)`; raw level/XP still grow past max.
  - XP is stored as `Experience` objects (level + XP into the level) in a live, mutable map from `getRawXpMap`, so the
    no-change check must snapshot level and XP **values**, not the objects.
  - `setLevel` keeps the XP within the level (so no progress loss), but **both `setLevel` and `addLevel` step one level
    at a time** (~35 ns per level). PMMO's **default max level is `Integer.MAX_VALUE`**, so capping at max alone doesn't
    bound the loop: a level book with a huge value froze the server thread for 74 s in testing. No grant goes past level
    1,000,000 (≈35 ms worst case); that ceiling acts as the effective max when PMMO's is higher.
  - `setLevel`/`addLevel` take `int`; the 1,000,000 ceiling keeps capped amounts in range.
  - `getLevel` is server-only (`Core.get(LogicalSide.SERVER)`), so client-side checks must not call it.
- **Datapacks need no code from us:** recipe results take `components`, loot tables have `minecraft:set_components`,
  and NeoForge ships `neoforge:add_table` (adds a loot table's drops to any other table, with conditions). Combined,
  that covers "add books to existing loot". Component data is decoded by our codec when the pack loads, so malformed
  shapes fail early; semantically invalid books (value 0 etc.) are reported on use.
- Payload handlers run on the main thread by default (no `enqueueWork` needed). Send with `PacketDistributor`;
  version the registrar (`versioned(...)`).
- `Screen.render` draws the background itself (`renderBackground`), so draw the panel after `super.render`.
  `mouseScrolled(x, y, scrollX, scrollY)`.
- Metadata is `src/main/templates/META-INF/neoforge.mods.toml` (dependency `type="required"`). The
  `src/main/resources/META-INF/mods.toml` file is a stale Forge leftover.
