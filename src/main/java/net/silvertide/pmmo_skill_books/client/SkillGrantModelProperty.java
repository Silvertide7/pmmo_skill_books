package net.silvertide.pmmo_skill_books.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.Rank;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;

// Models can't read item data, so models/item/skill_grant.json picks one by this number (overrides must stay sorted):
// (insignia ? 100 : 0) + rank offset. The color comes from the overlay tint, not the model.
public final class SkillGrantModelProperty {
    public static final ResourceLocation ID = PMMOSkillBooks.id("configuration");

    private static final float NO_DATA = 0;
    private static final int INSIGNIA_OFFSET = 100;

    private SkillGrantModelProperty() {}

    public static float getValue(ItemStack stack) {
        return SkillGrantData.of(stack)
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
