package net.silvertide.pmmo_skill_books.grant;

import harmonised.pmmo.api.APIUtils;
import harmonised.pmmo.config.Config;
import harmonised.pmmo.storage.Experience;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.ApplicationType;
import net.silvertide.pmmo_skill_books.data.SkillGrant;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.events.SkillGrantEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class SkillGranter {
    private static final int GRANT_PARTICLE_COUNT = 30;

    // PMMO's default max level is Integer.MAX_VALUE and it raises levels one at a time (~35 ns each): a book granting
    // billions of levels froze the server for over a minute. This caps that loop at about 35 ms.
    private static final long HIGHEST_GRANTABLE_LEVEL = 1_000_000;

    private SkillGranter() {}

    public static Optional<Component> findReadProblem(Player player, ItemStack book) {
        Optional<SkillGrantData> data = SkillGrantData.of(book);
        if (data.isEmpty()) {
            return Optional.of(Component.translatable("pmmo_skill_books.message.no_data_found"));
        }
        Optional<SkillGrant> grant = data.get().grant();
        if (grant.isEmpty()) {
            return Optional.of(data.get().describeProblem());
        }
        if (!canAfford(player, grant.get().xpLevelCost())) {
            return Optional.of(GrantMessages.notEnoughXpLevels(grant.get().xpLevelCost()));
        }
        return Optional.empty();
    }

    public static boolean grant(ServerPlayer player, ItemStack book, SkillGrant grant, String skill) {
        if (!canAfford(player, grant.xpLevelCost())) {
            GrantMessages.sendError(player, GrantMessages.notEnoughXpLevels(grant.xpLevelCost()));
            return false;
        }

        // PMMO keeps adding raw XP and levels past the max (it only caps the level it reports), so this check is ours.
        ApplicationType applicationType = grant.applicationType();
        long currentLevel = APIUtils.getLevel(skill, player);
        long maxLevel = Math.min(getMaxLevel(skill), HIGHEST_GRANTABLE_LEVEL);
        if (applicationType != ApplicationType.SET && currentLevel >= maxLevel) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.max_level"));
            return false;
        }

        long amount = capAmount(applicationType, grant.applicationValue(), currentLevel, maxLevel, xpIntoLevel(player, skill));

        // A SET may lower a skill on purpose, but the cap must never be what lowers it.
        boolean cappedBelowCurrent = amount < grant.applicationValue() && amount < currentLevel;
        if (applicationType == ApplicationType.SET && (amount == currentLevel || cappedBelowCurrent)) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.no_effect"));
            return false;
        }

        if (NeoForge.EVENT_BUS.post(new SkillGrantEvent.Pre(player, skill, applicationType, amount)).isCanceled()) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.grant_cancelled"));
            return false;
        }

        if (!applyThroughPmmo(player, skill, applicationType, amount)) {
            return false;
        }

        player.displayClientMessage(GrantMessages.effect(applicationType, amount, GrantMessages.skillName(skill)), true);
        payCosts(player, book, grant.xpLevelCost());
        spawnGrantParticles(player);
        NeoForge.EVENT_BUS.post(new SkillGrantEvent.Post(player, skill, applicationType, amount));
        return true;
    }

    private static long capAmount(ApplicationType applicationType, long value, long currentLevel, long maxLevel, long xpIntoLevel) {
        return switch (applicationType) {
            case LEVEL -> Math.min(value, maxLevel - currentLevel);
            // PMMO adds without an overflow check, and a negative total steps the skill down to level 0.
            case XP -> Math.min(value, Long.MAX_VALUE - xpIntoLevel);
            case SET -> Math.min(value, maxLevel);
        };
    }

    private static long xpIntoLevel(ServerPlayer player, String skill) {
        Experience experience = APIUtils.getRawXpMap(player).get(skill);
        return experience == null ? 0 : experience.getXp();
    }

    private static boolean applyThroughPmmo(ServerPlayer player, String skill, ApplicationType applicationType, long amount) {
        // No change usually means another mod cancelled PMMO's XpEvent. Every skill is compared because PMMO skill
        // groups spread XP over several skills.
        Map<String, SkillProgress> progressBefore = snapshotProgress(player);
        try {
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

        if (snapshotProgress(player).equals(progressBefore)) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_books.message.no_effect"));
            return false;
        }
        return true;
    }

    private record SkillProgress(long level, long xpIntoLevel) {}

    private static Map<String, SkillProgress> snapshotProgress(ServerPlayer player) {
        // PMMO changes its Experience objects in place, so copy the values.
        Map<String, SkillProgress> snapshot = new HashMap<>();
        APIUtils.getRawXpMap(player).forEach((skill, experience) ->
                snapshot.put(skill, new SkillProgress(experience.getLevel().getLevel(), experience.getXp())));
        return snapshot;
    }

    // ponytail: APIUtils has no max level getter, so this mirrors PMMO's own getLevel cap. Recheck after a PMMO bump.
    private static long getMaxLevel(String skill) {
        return Config.skills().get(skill).getMaxLevel();
    }

    private static boolean canAfford(Player player, int xpLevelCost) {
        return player.getAbilities().instabuild || xpLevelCost <= 0 || player.experienceLevel >= xpLevelCost;
    }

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
