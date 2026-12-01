package net.silvertide.pmmo_skill_books.grant;

import harmonised.pmmo.api.APIUtils;
import harmonised.pmmo.config.SkillsConfig;
import harmonised.pmmo.config.codecs.SkillData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.ApplicationType;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.events.custom.SkillGrantEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Applies skill grants through PMMO: checks the XP level cost and the skill's max level, fires {@link SkillGrantEvent},
 * calls PMMO, then consumes the book and the XP levels. The book and levels are only consumed if PMMO changed something.
 */
public final class SkillGranter {
    private static final int GRANT_PARTICLE_COUNT = 30;

    private SkillGranter() {}

    /** Why the player can't start reading this book, or empty if they can. Safe to call on either side. */
    public static Optional<Component> findReadProblem(Player player, ItemStack book) {
        Optional<SkillGrantData> data = SkillGrantData.read(book);
        if (data.isEmpty()) {
            return Optional.of(SkillGrantData.describeInvalidData(book));
        }
        if (!canAfford(player, data.get().xpLevelCost())) {
            return Optional.of(GrantMessages.notEnoughXpLevels(data.get().xpLevelCost()));
        }
        return Optional.empty();
    }

    /**
     * Grants one of the book's skills. Returns false if nothing was granted, after telling the player why;
     * the book and XP levels are kept in that case.
     */
    public static boolean grant(ServerPlayer player, ItemStack book, SkillGrantData data, String skill) {
        if (!canAfford(player, data.xpLevelCost())) {
            GrantMessages.sendError(player, GrantMessages.notEnoughXpLevels(data.xpLevelCost()));
            return false;
        }

        // PMMO keeps adding raw XP past the max level (it only caps the level it reports), so this check is ours.
        ApplicationType applicationType = data.applicationType();
        int currentLevel = APIUtils.getLevel(skill, player);
        int maxLevel = getMaxLevel(skill);
        if (applicationType != ApplicationType.SET && currentLevel >= maxLevel) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.max_level"));
            return false;
        }

        long amount = capAtMaxLevel(applicationType, data.applicationValue(), currentLevel, maxLevel);

        // PMMO's setLevel resets XP to the start of that level, so setting the current level would only erase progress.
        if (applicationType == ApplicationType.SET && amount == currentLevel) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.no_effect"));
            return false;
        }

        if (MinecraftForge.EVENT_BUS.post(new SkillGrantEvent.Pre(player, skill, applicationType, amount))) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.grant_cancelled"));
            return false;
        }

        if (!applyThroughPmmo(player, skill, applicationType, amount)) {
            return false;
        }

        player.displayClientMessage(GrantMessages.effect(applicationType, amount, GrantMessages.skillName(skill)), true);
        payCosts(player, book, data.xpLevelCost());
        spawnGrantParticles(player);
        MinecraftForge.EVENT_BUS.post(new SkillGrantEvent.Post(player, skill, applicationType, amount));
        return true;
    }

    /**
     * PMMO throws if addLevel or setLevel go past its level table, so LEVEL and SET amounts are capped at the max level.
     * XP amounts are never capped.
     */
    private static long capAtMaxLevel(ApplicationType applicationType, long value, int currentLevel, int maxLevel) {
        return switch (applicationType) {
            case LEVEL -> Math.min(value, maxLevel - currentLevel);
            case XP -> value;
            case SET -> Math.min(value, maxLevel);
        };
    }

    /** Returns false, after telling the player why, if PMMO failed or changed nothing. */
    private static boolean applyThroughPmmo(ServerPlayer player, String skill, ApplicationType applicationType, long amount) {
        // An unchanged XP map means nothing happened, usually because another mod cancelled PMMO's XpEvent.
        // Comparing the whole map, not just this skill, also covers PMMO skill groups that spread XP over several skills.
        Map<String, Long> xpBefore = new HashMap<>(APIUtils.getRawXpMap(player));
        try {
            // Both casts are safe: capAtMaxLevel keeps LEVEL and SET amounts at or below an int max level.
            switch (applicationType) {
                case LEVEL -> APIUtils.addLevel(skill, player, (int) amount);
                case XP -> APIUtils.addXp(skill, player, amount);
                case SET -> APIUtils.setLevel(skill, player, (int) amount);
            }
        } catch (RuntimeException pmmoError) {
            PMMOSkillBooks.LOGGER.warn("PMMO failed to grant {} {} {} to {}", applicationType, amount, skill, player.getName().getString(), pmmoError);
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.use_book_error"));
            return false;
        }

        if (APIUtils.getRawXpMap(player).equals(xpBefore)) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.no_effect"));
            return false;
        }
        return true;
    }

    // ponytail: reads PMMO internals because APIUtils has no max level getter. It mirrors
    // PmmoSavedData.getPlayerSkillLevel, so recheck it whenever the PMMO version is bumped.
    private static int getMaxLevel(String skill) {
        return SkillsConfig.SKILLS.get().getOrDefault(skill, SkillData.Builder.getDefault()).getMaxLevel();
    }

    private static boolean canAfford(Player player, int xpLevelCost) {
        return player.getAbilities().instabuild || xpLevelCost <= 0 || player.experienceLevel >= xpLevelCost;
    }

    /** Creative players keep the book and their XP levels. */
    private static void payCosts(ServerPlayer player, ItemStack book, int xpLevelCost) {
        if (player.getAbilities().instabuild) {
            return;
        }
        book.shrink(1);
        if (xpLevelCost > 0) {
            player.setExperienceLevels(player.experienceLevel - xpLevelCost);
        }
    }

    private static void spawnGrantParticles(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < GRANT_PARTICLE_COUNT; i++) {
            double x = player.getX() + level.random.nextDouble();
            double z = player.getZ() + level.random.nextDouble();
            level.sendParticles(ParticleTypes.ENCHANT, x, player.getY() + 1, z, 1, 0, 0, 0, 1);
        }
    }
}
