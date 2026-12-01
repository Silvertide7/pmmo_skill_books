package net.silvertide.pmmo_skill_books;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.silvertide.pmmo_skill_books.registry.ItemRegistry;
import net.silvertide.pmmo_skill_books.registry.LootModifierRegistry;
import net.silvertide.pmmo_skill_books.registry.TabRegistry;
import org.slf4j.Logger;

@Mod(PMMOSkillBooks.MOD_ID)
public class PMMOSkillBooks {
    public static final String MOD_ID = "pmmo_skill_books";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PMMOSkillBooks() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ItemRegistry.register(modEventBus);
        TabRegistry.register(modEventBus);
        LootModifierRegistry.register(modEventBus);
    }

    /** A resource location in this mod's namespace. */
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
