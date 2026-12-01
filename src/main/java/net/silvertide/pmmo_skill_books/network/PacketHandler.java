package net.silvertide.pmmo_skill_books.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.network.client_packets.CB_CloseSkillGrantScreen;
import net.silvertide.pmmo_skill_books.network.server_packets.SB_GrantSkill;

@EventBusSubscriber(modid = PMMOSkillBooks.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class PacketHandler {
    // Bump when a packet or the component's network format changes; mismatched versions refuse to connect.
    private static final String PROTOCOL_VERSION = "2";

    private PacketHandler() {}

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar(PMMOSkillBooks.MOD_ID)
                .versioned(PROTOCOL_VERSION)
                .playToServer(SB_GrantSkill.TYPE, SB_GrantSkill.STREAM_CODEC, SB_GrantSkill::handle)
                .playToClient(CB_CloseSkillGrantScreen.TYPE, CB_CloseSkillGrantScreen.STREAM_CODEC, CB_CloseSkillGrantScreen::handle);
    }
}
