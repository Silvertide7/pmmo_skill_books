package net.silvertide.pmmo_skill_books.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.Rank;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;

/**
 * Picks the skill grant item's model. Item models can't read NBT, so this turns the texture type and rank into one
 * number, and the overrides in models/item/skill_grant.json map each number to a model:
 * <pre>(insignia ? 100 : 0) + rank (plain 0, iron 20, gold 40, emerald 60, diamond 80)</pre>
 * The color isn't part of it: every model is a greyscale overlay tinted with the item's color
 * (see {@link ClientModEvents#onRegisterItemColors}) under an untinted base.
 */
public final class SkillGrantModelProperty {
    /** The predicate name used in skill_grant.json. */
    public static final ResourceLocation ID = PMMOSkillBooks.id("configuration");

    private static final float NO_DATA = 0;
    private static final int INSIGNIA_OFFSET = 100;

    private SkillGrantModelProperty() {}

    public static float getValue(ItemStack stack) {
        return SkillGrantData.read(stack)
                .map(data -> (float) ((data.textureType() == TextureType.INSIGNIA ? INSIGNIA_OFFSET : 0) + rankOffset(data.rank())))
                .orElse(NO_DATA);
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
