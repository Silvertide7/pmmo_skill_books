package net.silvertide.pmmo_skill_books.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.grant.GrantMessages;

import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What a skill grant item does and how it looks, stored in the stack's NBT under the "pmmo_skill_books" tag.
 * <p>
 * {@link #read} only returns valid data: at least one skill, a known application type, and a value above 0.
 * Unknown texture types, ranks and colors fall back to the defaults instead of failing.
 *
 * @param nameKey          translation key for the item's name; empty keeps the default "Skill Book" name
 * @param skills           PMMO skill ids; with more than one, the player picks which skill to improve
 * @param applicationType  how the skill changes
 * @param applicationValue how much it changes: XP, levels, or the level to set
 * @param xpLevelCost      vanilla XP levels paid when used; 0 or less is free
 * @param color            RGB, stored as a {@link Color} name or "#rrggbb"
 */
public record SkillGrantData(String nameKey, List<String> skills, ApplicationType applicationType, long applicationValue,
                             int xpLevelCost, TextureType textureType, Rank rank, int color) {

    // NBT keys. These are part of the modpack-facing format, so never rename them.
    private static final String NBT_NAME = "name";
    private static final String NBT_SKILLS = "skills";
    private static final String NBT_APPLICATION_TYPE = "application_type";
    private static final String NBT_APPLICATION_VALUE = "application_value";
    private static final String NBT_XP_LEVEL_COST = "experience_cost";
    private static final String NBT_TEXTURE_TYPE = "texture_type";
    private static final String NBT_RANK = "rank";
    private static final String NBT_COLOR = "color";

    /** Past this many skills, the tooltip names the first few and counts the rest; the picker shows them all. */
    private static final int MAX_LISTED_SKILLS = 4;

    public static Optional<SkillGrantData> read(ItemStack stack) {
        return getModTag(stack).flatMap(SkillGrantData::fromTag);
    }

    /** Reads the contents of the "pmmo_skill_books" tag; same rules as {@link #read}. */
    public static Optional<SkillGrantData> fromTag(CompoundTag tag) {
        List<String> skills = readSkills(tag);
        ApplicationType applicationType = parseEnum(ApplicationType.class, tag.getString(NBT_APPLICATION_TYPE), null);
        long applicationValue = tag.getLong(NBT_APPLICATION_VALUE);
        if (skills.isEmpty() || applicationType == null || applicationValue <= 0) {
            return Optional.empty();
        }

        TextureType textureType = parseEnum(TextureType.class, tag.getString(NBT_TEXTURE_TYPE), TextureType.SKILLBOOK);
        return Optional.of(new SkillGrantData(
                tag.getString(NBT_NAME),
                skills,
                applicationType,
                applicationValue,
                tag.getInt(NBT_XP_LEVEL_COST),
                textureType,
                parseEnum(Rank.class, tag.getString(NBT_RANK), Rank.PLAIN),
                parseColor(tag.getString(NBT_COLOR), textureType)));
    }

    /** A message saying why {@link #read} found no valid data on this stack. */
    public static Component describeInvalidData(ItemStack stack) {
        return getModTag(stack)
                .map(SkillGrantData::describeInvalidTag)
                .orElse(Component.translatable("pmmo_skill_books.message.no_data_found"));
    }

    /** A message saying why {@link #fromTag} rejected this tag. */
    public static Component describeInvalidTag(CompoundTag tag) {
        if (readSkills(tag).isEmpty()) {
            return Component.translatable("pmmo_skill_books.message.no_skill_specified");
        }
        String applicationType = tag.getString(NBT_APPLICATION_TYPE);
        if (applicationType.isEmpty()) {
            return Component.translatable("pmmo_skill_books.message.no_application_type");
        }
        if (parseEnum(ApplicationType.class, applicationType, null) == null) {
            return Component.translatable("pmmo_skill_books.message.wrong_application_type");
        }
        return Component.translatable("pmmo_skill_books.message.value_zero_or_less");
    }

    public void writeTo(ItemStack stack) {
        stack.getOrCreateTag().put(PMMOSkillBooks.MOD_ID, toTag());
    }

    /** The contents of the "pmmo_skill_books" tag. */
    public CompoundTag toTag() {
        ListTag skillsTag = new ListTag();
        skills.forEach(skill -> skillsTag.add(StringTag.valueOf(skill)));

        CompoundTag tag = new CompoundTag();
        tag.putString(NBT_NAME, nameKey);
        tag.put(NBT_SKILLS, skillsTag);
        tag.putString(NBT_APPLICATION_TYPE, lowercaseName(applicationType));
        tag.putLong(NBT_APPLICATION_VALUE, applicationValue);
        tag.putInt(NBT_XP_LEVEL_COST, xpLevelCost);
        tag.putString(NBT_TEXTURE_TYPE, lowercaseName(textureType));
        tag.putString(NBT_RANK, lowercaseName(rank));
        tag.putString(NBT_COLOR, Color.byRgb(color, textureType).map(SkillGrantData::lowercaseName).orElse(String.format("#%06x", color)));
        return tag;
    }

    /** True when the player picks which of several skills to improve. */
    public boolean offersChoice() {
        return skills.size() > 1;
    }

    /** "Mining" for one skill, "[Mining, Combat, or Magic]" for several, "[Mining, Combat, Magic, or 9 more]" past four. */
    public Component skillNamesText() {
        if (!offersChoice()) {
            return GrantMessages.skillName(skills.get(0));
        }

        boolean tooManyToList = skills.size() > MAX_LISTED_SKILLS;
        int namedCount = tooManyToList ? MAX_LISTED_SKILLS - 1 : skills.size() - 1;
        MutableComponent named = Component.empty();
        for (int i = 0; i < namedCount; i++) {
            if (i > 0) named.append(", ");
            named.append(GrantMessages.skillName(skills.get(i)));
        }
        if (tooManyToList) {
            return Component.translatable("pmmo_skill_books.message.skill_choice_more", named, skills.size() - namedCount);
        }
        Component last = GrantMessages.skillName(skills.get(skills.size() - 1));
        return Component.translatable("pmmo_skill_books.message.skill_choice", named, last);
    }

    private static Optional<CompoundTag> getModTag(ItemStack stack) {
        CompoundTag stackTag = stack.getTag();
        if (stackTag == null || !stackTag.contains(PMMOSkillBooks.MOD_ID, Tag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        return Optional.of(stackTag.getCompound(PMMOSkillBooks.MOD_ID));
    }

    private static List<String> readSkills(CompoundTag tag) {
        return tag.getList(NBT_SKILLS, Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
    }

    // Locale.ROOT matters: in Turkish, "insignia".toUpperCase() is "İNSİGNİA", which matches no enum constant.
    private static <E extends Enum<E>> E parseEnum(Class<E> enumClass, String value, E fallback) {
        try {
            return Enum.valueOf(enumClass, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknownValue) {
            return fallback;
        }
    }

    /** A {@link Color} name or "#rrggbb". Anything else is blue. */
    private static int parseColor(String value, TextureType textureType) {
        String hexDigits = value.startsWith("#") ? value.substring(1) : "";
        // Checks each digit, because Integer.parseInt would also accept a sign, like "#-12345".
        if (hexDigits.length() == 6 && hexDigits.chars().allMatch(HexFormat::isHexDigit)) {
            return HexFormat.fromHexDigits(hexDigits);
        }
        return parseEnum(Color.class, value, Color.BLUE).rgb(textureType);
    }

    private static String lowercaseName(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
