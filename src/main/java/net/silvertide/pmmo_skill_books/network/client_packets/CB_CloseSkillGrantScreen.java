package net.silvertide.pmmo_skill_books.network.client_packets;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.client.ClientHooks;
import org.jetbrains.annotations.NotNull;

public record CB_CloseSkillGrantScreen() implements CustomPacketPayload {
    public static final CB_CloseSkillGrantScreen INSTANCE = new CB_CloseSkillGrantScreen();
    public static final Type<CB_CloseSkillGrantScreen> TYPE = new Type<>(PMMOSkillBooks.id("cb_close_skill_grant_screen"));
    public static final StreamCodec<ByteBuf, CB_CloseSkillGrantScreen> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    public static void handle(CB_CloseSkillGrantScreen packet, IPayloadContext context) {
        ClientHooks.closeSkillGrantScreen();
    }

    @Override
    public @NotNull Type<CB_CloseSkillGrantScreen> type() {
        return TYPE;
    }
}
