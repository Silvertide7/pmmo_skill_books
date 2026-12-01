package net.silvertide.pmmo_skill_books.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.network.client_packets.CB_CloseSkillGrantScreen;
import net.silvertide.pmmo_skill_books.network.server_packets.SB_GrantSkill;

/** The mod's network channel. Packet names start with SB_ (sent to the server) or CB_ (sent to the client). */
public final class PacketHandler {
    // Bump this whenever a packet's format changes, so mismatched clients and servers refuse to connect.
    private static final String PROTOCOL_VERSION = "2";

    private static SimpleChannel channel;
    private static int nextPacketId = 0;

    private PacketHandler() {}

    public static void register() {
        channel = NetworkRegistry.ChannelBuilder
                .named(PMMOSkillBooks.id("main"))
                .networkProtocolVersion(() -> PROTOCOL_VERSION)
                .clientAcceptedVersions(PROTOCOL_VERSION::equals)
                .serverAcceptedVersions(PROTOCOL_VERSION::equals)
                .simpleChannel();

        channel.messageBuilder(CB_CloseSkillGrantScreen.class, nextPacketId++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(CB_CloseSkillGrantScreen::new)
                .encoder(CB_CloseSkillGrantScreen::encode)
                .consumerMainThread(CB_CloseSkillGrantScreen::handle)
                .add();

        channel.messageBuilder(SB_GrantSkill.class, nextPacketId++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(SB_GrantSkill::decode)
                .encoder(SB_GrantSkill::encode)
                .consumerMainThread(SB_GrantSkill::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        channel.sendToServer(message);
    }

    public static <MSG> void sendToClient(ServerPlayer player, MSG message) {
        channel.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
