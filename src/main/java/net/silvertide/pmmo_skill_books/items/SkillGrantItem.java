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
import net.silvertide.pmmo_skill_books.client.ClientHooks;
import net.silvertide.pmmo_skill_books.data.SkillGrant;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.grant.GrantMessages;
import net.silvertide.pmmo_skill_books.grant.PendingSkillChoices;
import net.silvertide.pmmo_skill_books.grant.SkillGranter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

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

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack book, @NotNull Level level, @NotNull LivingEntity entity) {
        Optional<SkillGrant> grant = SkillGrant.of(book);
        if (grant.isEmpty() || !(entity instanceof Player player)) {
            return book;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            if (grant.get().offersChoice()) {
                PendingSkillChoices.start(serverPlayer, book);
            } else {
                SkillGranter.grant(serverPlayer, book, grant.get(), grant.get().skills().get(0));
            }
        } else if (level.isClientSide() && grant.get().offersChoice()) {
            // Only reached on a client, so a dedicated server never loads the client class.
            ClientHooks.openSkillGrantScreen(player, grant.get());
        }
        return book;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return READ_TIME_TICKS;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        SkillGrant.of(stack).ifPresent(grant -> {
            tooltip.add(GrantMessages.effect(grant.applicationType(), grant.applicationValue(), GrantMessages.skillNames(grant.skills()))
                    .withStyle(GrantMessages.EFFECT_STYLE));
            if (grant.xpLevelCost() > 0) {
                tooltip.add(GrantMessages.xpLevelCost(grant.xpLevelCost()).withStyle(GrantMessages.COST_STYLE));
            }
        });
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public @NotNull String getDescriptionId(@NotNull ItemStack stack) {
        return SkillGrantData.of(stack)
                .map(SkillGrantData::nameKey)
                .filter(nameKey -> !nameKey.isEmpty())
                .orElseGet(() -> super.getDescriptionId(stack));
    }
}
