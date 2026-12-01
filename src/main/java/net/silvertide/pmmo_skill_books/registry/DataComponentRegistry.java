package net.silvertide.pmmo_skill_books.registry;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;

public final class DataComponentRegistry {
    private static final DeferredRegister.DataComponents DATA_COMPONENT_TYPES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PMMOSkillBooks.MOD_ID);

    // The id is part of the modpack-facing format: never rename it.
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SkillGrantData>> SKILL_GRANT_DATA =
            DATA_COMPONENT_TYPES.registerComponentType("skill_grant_data",
                    builder -> builder.persistent(SkillGrantData.CODEC).networkSynchronized(SkillGrantData.STREAM_CODEC));

    private DataComponentRegistry() {}

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENT_TYPES.register(modEventBus);
    }
}
