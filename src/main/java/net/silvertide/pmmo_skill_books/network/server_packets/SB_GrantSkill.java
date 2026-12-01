package net.silvertide.pmmo_skill_books.network.server_packets;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.SkillGrant;
import net.silvertide.pmmo_skill_books.grant.GrantMessages;
import net.silvertide.pmmo_skill_books.grant.PendingSkillChoices;
import net.silvertide.pmmo_skill_books.grant.SkillGranter;
import net.silvertide.pmmo_skill_books.network.client_packets.CB_CloseSkillGrantScreen;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public record SB_GrantSkill(String pickedSkill) implements CustomPacketPayload {
    public static final Type<SB_GrantSkill> TYPE = new Type<>(PMMOSkillBooks.id("sb_grant_skill"));
    public static final StreamCodec<ByteBuf, SB_GrantSkill> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(SB_GrantSkill::new, SB_GrantSkill::pickedSkill);

    public static void handle(SB_GrantSkill packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            grantPickedSkill(player, packet.pickedSkill());
        }
    }

    private static void grantPickedSkill(ServerPlayer player, String pickedSkill) {
        Optional<ItemStack> book = PendingSkillChoices.findHeldBook(player);
        if (book.isEmpty()) {
            GrantMessages.sendError(player, Component.translatable("pmmo_skill_book.network.no_item_in_hand"));
            PacketDistributor.sendToPlayer(player, CB_CloseSkillGrantScreen.INSTANCE);
            return;
        }

        Optional<SkillGrant> grant = SkillGrant.of(book.get());
        boolean pickedSkillIsOnBook = grant.isPresent() && grant.get().skills().contains(pickedSkill);

        if (pickedSkillIsOnBook && SkillGranter.grant(player, book.get(), grant.get(), pickedSkill)) {
            PendingSkillChoices.finish(player);
            PacketDistributor.sendToPlayer(player, CB_CloseSkillGrantScreen.INSTANCE);
        }
    }

    @Override
    public @NotNull Type<SB_GrantSkill> type() {
        return TYPE;
    }
}
