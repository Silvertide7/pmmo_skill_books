package net.silvertide.pmmo_skill_books.grant;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pmmo_skill_books.data.ApplicationType;

import java.util.List;

public final class GrantMessages {
    public static final Style ERROR_STYLE = Style.EMPTY.withColor(0xFE7878);
    public static final Style EFFECT_STYLE = Style.EMPTY.withColor(0x35ACFF);
    public static final Style COST_STYLE = Style.EMPTY.withColor(0xFF8D8D);

    private static final int MAX_LISTED_SKILLS = 4;

    private GrantMessages() {}

    public static MutableComponent skillName(String skill) {
        return Component.translatable("pmmo." + skill);
    }

    public static Component skillNames(List<String> skills) {
        if (skills.size() == 1) {
            return skillName(skills.get(0));
        }

        boolean tooManyToList = skills.size() > MAX_LISTED_SKILLS;
        int namedCount = tooManyToList ? MAX_LISTED_SKILLS - 1 : skills.size() - 1;
        MutableComponent named = Component.empty();
        for (int i = 0; i < namedCount; i++) {
            if (i > 0) named.append(", ");
            named.append(skillName(skills.get(i)));
        }
        if (tooManyToList) {
            return Component.translatable("pmmo_skill_books.message.skill_choice_more", named, skills.size() - namedCount);
        }
        return Component.translatable("pmmo_skill_books.message.skill_choice", named, skillName(skills.get(skills.size() - 1)));
    }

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
        String key = xpLevelCost == 1 ? "pmmo_skill_books.message.not_enough_experience" : "pmmo_skill_books.message.not_enough_experience_plural";
        return Component.translatable(key, xpLevelCost);
    }

    public static void sendError(Player player, Component message) {
        player.sendSystemMessage(message.copy().withStyle(ERROR_STYLE));
    }
}
