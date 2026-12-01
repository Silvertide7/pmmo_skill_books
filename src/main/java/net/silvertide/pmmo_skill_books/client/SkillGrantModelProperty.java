package net.silvertide.pmmo_skill_books.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.Color;
import net.silvertide.pmmo_skill_books.data.Rank;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;

import java.util.EnumSet;
import java.util.Set;

/**
 * Picks the skill grant item's texture. Item models can't read NBT, so this turns the texture type, color and rank
 * into one number, and the overrides in models/item/skill_grant.json map each number to a model:
 * <pre>books:     color (1-13) + rank
 * insignias: 100 + rank</pre>
 * where rank is plain 0, iron 20, gold 40, emerald 60, diamond 80. Insignias are a base plus an overlay tinted with the
 * item's color (see {@link ClientModEvents#onRegisterItemColors}), so the color isn't part of their number.
 * Minecraft uses the last override whose number is at or below this value, so the JSON overrides must stay sorted.
 */
public final class SkillGrantModelProperty {
    /** The predicate name used in skill_grant.json. */
    public static final ResourceLocation ID = PMMOSkillBooks.id("configuration");

    private static final float NO_DATA = 0;
    private static final int INSIGNIA_OFFSET = 100;

    // The pre-colored book art. Other colors (including hex colors without a name) become blue, because Minecraft
    // would otherwise show whichever override has the next lower number, so a red book would render green.
    private static final Set<Color> SKILL_BOOK_COLORS = EnumSet.of(Color.GREEN, Color.BLUE, Color.BLACK, Color.PURPLE);

    private SkillGrantModelProperty() {}

    public static float getValue(ItemStack stack) {
        return SkillGrantData.read(stack).map(data -> {
            if (data.textureType() == TextureType.INSIGNIA) {
                return (float) (INSIGNIA_OFFSET + rankOffset(data.rank()));
            }

            Color color = Color.byRgb(data.color()).filter(SKILL_BOOK_COLORS::contains).orElse(Color.BLUE);
            return (float) (colorOffset(color) + rankOffset(data.rank()));
        }).orElse(NO_DATA);
    }

    private static int colorOffset(Color color) {
        return switch (color) {
            case TEAL -> 1;
            case ORANGE -> 2;
            case LIGHT_PURPLE -> 3;
            case WHITE -> 4;
            case GREEN -> 5;
            case RED -> 6;
            case BLUE -> 7;
            case YELLOW -> 8;
            case LIGHT_GREEN -> 9;
            case BLACK -> 10;
            case PINK -> 11;
            case PURPLE -> 12;
            case LIGHT_BLUE -> 13;
        };
    }

    private static int rankOffset(Rank rank) {
        return switch (rank) {
            case PLAIN -> 0;
            case IRON -> 20;
            case GOLD -> 40;
            case EMERALD -> 60;
            case DIAMOND -> 80;
        };
    }
}
