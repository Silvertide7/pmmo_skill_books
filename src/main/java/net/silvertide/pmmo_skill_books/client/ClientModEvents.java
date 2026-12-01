package net.silvertide.pmmo_skill_books.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.Color;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;
import net.silvertide.pmmo_skill_books.registry.ItemRegistry;

/** Client-only setup on the mod event bus. */
@Mod.EventBusSubscriber(modid = PMMOSkillBooks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    /**
     * item/generated gives each layer its own tint index. The overlay is layer0 so the untinted base (layer1) draws
     * over it where they overlap, the same way vanilla potions draw the bottle over the liquid.
     */
    private static final int OVERLAY_TINT_INDEX = 0;
    private static final int NO_TINT = -1;

    private ClientModEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ItemRegistry.SKILL_GRANT.get(),
                SkillGrantModelProperty.ID,
                (stack, level, entity, seed) -> SkillGrantModelProperty.getValue(stack)));
    }

    /** Tints the overlay layer with the item's color. Items without valid data (like the creative tab icon) are blue books. */
    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        // ponytail: reads the NBT for every tinted quad each frame, like vanilla potions. Cache by stack if it ever profiles hot.
        event.register(
                (stack, tintIndex) -> tintIndex == OVERLAY_TINT_INDEX
                        ? SkillGrantData.read(stack).map(SkillGrantData::color).orElse(Color.BLUE.rgb(TextureType.SKILLBOOK))
                        : NO_TINT,
                ItemRegistry.SKILL_GRANT.get());
    }
}
