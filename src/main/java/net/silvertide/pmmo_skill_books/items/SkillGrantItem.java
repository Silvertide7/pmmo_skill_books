package net.silvertide.pmmo_skill_books.items;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.silvertide.pmmo_skill_books.client.ClientHooks;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.grant.GrantMessages;
import net.silvertide.pmmo_skill_books.grant.PendingSkillChoices;
import net.silvertide.pmmo_skill_books.grant.SkillGranter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * The skill book / insignia. Every variant is this one item: its {@link SkillGrantData} NBT decides what it grants
 * and how it looks.
 * <p>
 * The player holds use to read it for {@link #READ_TIME_TICKS}. A single-skill book is then granted right away; a
 * multi-skill book opens the skill picker screen, and the server waits for the player's pick.
 */
public class SkillGrantItem extends Item {
    private static final int READ_TIME_TICKS = 50;

    public SkillGrantItem() {
        super(new Properties().stacksTo(1).fireResistant());
    }

    // Runs on both sides so the animation starts without waiting for the server. A refused use still returns consume:
    // the client keeps trying the other hand unless the result consumes the action.
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        Optional<Component> readProblem = SkillGranter.findReadProblem(player, book);
        if (readProblem.isPresent()) {
            if (!level.isClientSide()) {
                GrantMessages.sendError(player, readProblem.get());
            }
            return InteractionResultHolder.consume(book);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(book);
    }

    // Called on the server when reading finishes, then on the client when the server tells it so.
    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack book, @NotNull Level level, @NotNull LivingEntity entity) {
        Optional<SkillGrantData> data = SkillGrantData.read(book);
        if (data.isEmpty() || !(entity instanceof Player player)) {
            return book;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            if (data.get().offersChoice()) {
                PendingSkillChoices.start(serverPlayer, book);
            } else {
                SkillGranter.grant(serverPlayer, book, data.get(), data.get().skills().get(0));
            }
        } else if (data.get().offersChoice()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openSkillGrantScreen(player, data.get()));
        }
        return book;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return READ_TIME_TICKS;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        SkillGrantData.read(stack).ifPresent(data -> {
            tooltip.add(GrantMessages.effect(data.applicationType(), data.applicationValue(), data.skillNamesText())
                    .withStyle(GrantMessages.EFFECT_STYLE));
            if (data.xpLevelCost() > 0) {
                tooltip.add(GrantMessages.xpLevelCost(data.xpLevelCost()).withStyle(GrantMessages.COST_STYLE));
            }
        });
        super.appendHoverText(stack, level, tooltip, flag);
    }

    /** Uses the name key from the NBT, so each variant can have its own name. */
    @Override
    public @NotNull String getDescriptionId(@NotNull ItemStack stack) {
        return SkillGrantData.read(stack)
                .map(SkillGrantData::nameKey)
                .filter(nameKey -> !nameKey.isEmpty())
                .orElseGet(() -> super.getDescriptionId(stack));
    }
}
