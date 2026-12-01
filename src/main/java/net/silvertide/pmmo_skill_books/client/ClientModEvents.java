package net.silvertide.pmmo_skill_books.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.registry.ItemRegistry;

/** Client-only setup on the mod event bus. */
@Mod.EventBusSubscriber(modid = PMMOSkillBooks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ItemRegistry.SKILL_GRANT.get(),
                SkillGrantModelProperty.ID,
                (stack, level, entity, seed) -> SkillGrantModelProperty.getValue(stack)));
    }
}
