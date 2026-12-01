package net.silvertide.pmmo_skill_books.network.client_packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.silvertide.pmmo_skill_books.client.ClientHooks;

import java.util.function.Supplier;

/** Server to client: closes the skill picker screen after the picked skill was granted, or the book is gone. */
public class CB_CloseSkillGrantScreen {
    public CB_CloseSkillGrantScreen() {}

    public CB_CloseSkillGrantScreen(FriendlyByteBuf buf) {}

    public void encode(FriendlyByteBuf buf) {}

    public static void handle(CB_CloseSkillGrantScreen packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::closeSkillGrantScreen));
        context.setPacketHandled(true);
    }
}
