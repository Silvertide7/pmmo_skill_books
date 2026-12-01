package net.silvertide.pmmo_skill_books.grant;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pmmo_skill_books.data.ApplicationType;

/**
 * Player-facing text shared by the tooltip, the skill picker screen and the grant itself.
 * Everything is a translatable component, so it renders in the player's language even when the server builds it.
 */
public final class GrantMessages {
    public static final Style ERROR_STYLE = Style.EMPTY.withColor(0xFE7878);
    public static final Style EFFECT_STYLE = Style.EMPTY.withColor(0x35ACFF);
    public static final Style COST_STYLE = Style.EMPTY.withColor(0xFF8D8D);

    private GrantMessages() {}

    /** A PMMO skill's display name, from PMMO's own lang file. */
    public static MutableComponent skillName(String skill) {
        return Component.translatable("pmmo." + skill);
    }

    /** What a grant does, like "+3 Mining Levels" or "Set Mining to level 10". */
    public static MutableComponent effect(ApplicationType applicationType, long amount, Component skill) {
        String key = switch (applicationType) {
            case LEVEL -> amount > 1 ? "pmmo_skill_books.message.levels_effect" : "pmmo_skill_books.message.level_effect";
            case XP -> "pmmo_skill_books.message.experience_effect";
            case SET -> "pmmo_skill_books.message.set_effect";
        };
        return Component.translatable(key, amount, skill);
    }

    public static MutableComponent xpLevelCost(int xpLevelCost) {
        String key = xpLevelCost == 1 ? "pmmo_skill_books.hovertext.experience_cost" : "pmmo_skill_books.hovertext.experience_cost_plural";
        return Component.translatable(key, xpLevelCost);
    }

    public static MutableComponent notEnoughXpLevels(int xpLevelCost) {
        return Component.translatable("pmmo_skill_books.message.not_enough_experience", xpLevelCost);
    }

    public static void sendError(Player player, Component message) {
        player.sendSystemMessage(message.copy().withStyle(ERROR_STYLE));
    }
}
