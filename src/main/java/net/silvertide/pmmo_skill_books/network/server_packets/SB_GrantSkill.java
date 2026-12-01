package net.silvertide.pmmo_skill_books.network.server_packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.grant.PendingSkillChoices;
import net.silvertide.pmmo_skill_books.grant.SkillGranter;
import net.silvertide.pmmo_skill_books.network.PacketHandler;
import net.silvertide.pmmo_skill_books.network.client_packets.CB_CloseSkillGrantScreen;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client to server: the skill the player picked on the skill picker screen.
 * Everything else is read on the server from the book the player finished reading, never from the client.
 */
public record SB_GrantSkill(String pickedSkill) {
    public static SB_GrantSkill decode(FriendlyByteBuf buf) {
        return new SB_GrantSkill(buf.readUtf());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(pickedSkill);
    }

    public static void handle(SB_GrantSkill packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                grantPickedSkill(player, packet.pickedSkill());
            }
        });
        context.setPacketHandled(true);
    }

    private static void grantPickedSkill(ServerPlayer player, String pickedSkill) {
        Optional<ItemStack> book = PendingSkillChoices.findHeldBook(player);
        if (book.isEmpty()) {
            player.displayClientMessage(Component.translatable("pmmo_skill_book.network.no_item_in_hand"), true);
            PacketHandler.sendToClient(player, new CB_CloseSkillGrantScreen());
            return;
        }

        Optional<SkillGrantData> data = SkillGrantData.read(book.get());
        boolean pickedSkillIsOnBook = data.isPresent() && data.get().skills().contains(pickedSkill);

        // If the grant fails, grant() has already told the player why. The screen stays open so they can pick again.
        if (pickedSkillIsOnBook && SkillGranter.grant(player, book.get(), data.get(), pickedSkill)) {
            PendingSkillChoices.finish(player);
            PacketHandler.sendToClient(player, new CB_CloseSkillGrantScreen());
        }
    }
}
