package net.silvertide.pmmo_skill_books.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.Color;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;
import net.silvertide.pmmo_skill_books.registry.ItemRegistry;

@EventBusSubscriber(modid = PMMOSkillBooks.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    // The tinted overlay is layer0 so the untinted base (layer1) draws over it, like vanilla potions.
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

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) -> tintIndex == OVERLAY_TINT_INDEX ? FastColor.ARGB32.opaque(overlayRgb(stack)) : NO_TINT,
                ItemRegistry.SKILL_GRANT.get());
    }

    private static int overlayRgb(ItemStack stack) {
        return SkillGrantData.of(stack).map(SkillGrantData::color).orElse(Color.BLUE.rgb(TextureType.SKILLBOOK));
    }
}
