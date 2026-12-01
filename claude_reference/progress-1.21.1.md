# 1.21.1 NeoForge port: tracker

Spec: [spec.md](spec.md). Reference: branch `1.20.1-Forge`.

## Audit of the 1.21.1 code before the port (`9fbe8d7`)

### Bugs
- [x] B1 No max-level check: XP and level books are consumed on a skill already at max (PMMO keeps raw XP/levels growing past max).
- [x] B2 Level/set amounts uncapped: values above `int` throw (`Math.toIntExact`, caught as "something went wrong"); large values make PMMO 2.6 step one level at a time, e.g. `set 2000000000` would loop 2 billion times on the server thread.
- [x] B3 Book consumed even when PMMO changed nothing (another mod cancelled `XpEvent`).
- [x] B4 Multi-skill pick packet is trusted: it carries type/value/cost from the client and needs no finished read, so the read time can be skipped by sending the packet directly.
- [x] B5 `use()` only runs on the server and returns FAIL on the client, so the client never starts the reading animation itself and the use falls through to the offhand item.
- [x] B6 Skill names resolved on the server (`Component.getString()`): a dedicated server has no mod lang files, so the success message shows the raw key (`+1000 pmmo.mining XP`), and every player sees the server's language.
- [x] B7 `toUpperCase()` without `Locale.ROOT`: Turkish systems break `insignia`, `iron`, `diamond`, `white`, `pink`, `light_*`.
- [x] B8 Component `equals`/`hashCode` ignore `texture_type`: a book and an insignia with otherwise equal data compare equal (stacking/matching/sync).
- [x] B9 Picker draws every skill card below the previous one with no scrolling: books with more than 4 skills draw cards off the panel.
- [x] B10 Unknown color falls back to red in the model but the item is created blue elsewhere; inconsistent default.
- [x] B11 Level books in the creative tab reuse the XP books' names.
- [x] B12 `SkillGrantScreen.render` swallows every exception and silently closes the screen.
- [x] B13 Both packets send through PMMO's internal `harmonised.pmmo.network.Networking`, which can change or disappear in any PMMO update.
- [x] B14 PMMO not declared as a dependency in `neoforge.mods.toml`; missing PMMO crashes instead of a clear error.
- [x] B15 Stale Forge `src/main/resources/META-INF/mods.toml`; `pack.mcmeta` has an unexpanded `${mod_id}` and the 1.20.1 `pack_format`.
- [x] B16 `SkillGrantEvent` doc says Pre is not cancelable (it is).
- [x] B17 Common code calls client classes directly (`ClientUtil` from the item, `Minecraft` in the close-packet handler).
- [x] B18 `.gitignore` has `.DS_STORE` (wrong case), so `.DS_Store` files get tracked.

### Smells / structure
- [x] S1 `utils/` grab bag: `GUIUtil` (mostly unused: prettify*, playSound, spawnParticals, trimTextToWidth, getClassRankHorizOffset), `PMMOUtil` (unused), `PlayerMessenger` (one-line wrapper with a typo), `SkillGrantUtil` (half commented-out code), `DataComponentUtil` (thin wrappers).
- [x] S2 `UseSkillGrantResult` boolean+message pair; `ItemPropertyRegistry` is client logic in `registry/`.
- [x] S3 Component stores everything as raw strings and re-parses (with exceptions as control flow) on every call.
- [x] S4 Hard-coded colors (`0xfe7878`, …) and magic numbers repeated across classes.
- [x] S5 Screen: duplicated button code per button, hover state computed in render and read in input handlers.
- [x] S6 `ItemRegistry.SKILL_GRANT` is a mutable public static; registries not `final`.
- [x] S7 `io.netty.util.internal.StringUtil` used for string checks.
- [x] S8 Unused lang keys (`wrong_effect`, `network.no_skill/no_type/no_value/wrong_grant_item`), level-book names missing.
- [x] S9 `payCosts` re-checks `instanceof ServerPlayer` on a `ServerPlayer`.
- [x] S10 `enqueueWork` in payload handlers (NeoForge already runs them on the main thread).

### Performance
- [x] P1 Model property runs per item per frame: 3 string uppercases + `valueOf`, and **throws/catches an exception** for every fallback value (e.g. every book without a valid color, every frame).
- [x] P2 (new) Tint handler will run per tinted quad per frame: must read pre-parsed values, not parse strings.

## Port work
- [x] Data component: typed, lenient, lossless codec (spec §10); `SkillGrant` effect view
- [x] grant/: SkillGranter, PendingSkillChoices, GrantMessages
- [x] Item rewrite
- [x] client/: ClientModEvents (property + tint with alpha), ClientHooks, SkillGrantModelProperty
- [x] network/: versioned registrar, PacketDistributor, pick packet carries only the skill
- [x] events/SkillGrantEvent API (enum + long, docs)
- [x] registry cleanup, creative tab level-book names
- [x] Models (10 + skill_grant.json), delete old 50 models
- [x] Screen rewrite + scrollbar + peek
- [x] Lang, mods.toml, pack.mcmeta, .gitignore, README, CHANGELOG, version bump, CLAUDE.md
- [x] Datapack examples verified against `neoforge:add_table` / `set_components`
- [x] Self-audit 1 → fixes
- [x] Self-audit 2 → fixes

## Found and fixed during the port (beyond the audit above)
- [x] PMMO 2.6's default max level is `Integer.MAX_VALUE`, so the max-level cap bounded nothing: a huge level book took
  74 s of server-thread time. Added `HIGHEST_GRANTABLE_LEVEL` (1,000,000): now 28-57 ms worst case.
- [x] A capped SET could lower a skill that is above the ceiling; capping never lowers a skill now.
- [x] A refused use returned FAIL, which the client treats as "try the other hand". Returns consume now.
  **1.20.1-Forge 3.0.0 has the same bug** (returns FAIL on refusal): port this back.
- [x] Color RGB masked to 24 bits so code-built data with alpha bits can't write an unreadable 8-digit hex.

## Verification
- `./gradlew build` passes (`pmmo_skill_books-1.21.1-3.0.0.jar`).
- Temporary game test on `runGameTestServer` (deleted afterwards, see CLAUDE.md for how to recreate): 44/44 checks:
  old 2.1.1 NBT format decodes as a valid grant; sparse JSON gets defaults; invalid data decodes but has no grant and
  reports the right problem; unknown rank/texture/bad hex fall back; hex and named colors; encode writes all 8 keys;
  JSON and full ItemStack round trips; a recipe result with `components`; a loot table with `set_components`;
  `neoforge:add_table` adding a book to dirt drops; on a FakePlayer: level/set grants, set-to-current refused and book
  kept, XP level cost refused/paid, cancelled Pre keeps the book, PMMO-queued XP reports no effect and keeps the book,
  huge level capped quickly, XP/level at max refused, capped SET above the ceiling refused, deliberate lowering SET works.
- Not verified in a real client: textures/tint rendering, the picker (scrollbar, peek, buttons), tooltip, reading
  animation, offhand behaviour, multiplayer pick flow.
