package net.silvertide.pmmo_skill_books.registry;

import com.mojang.serialization.Codec;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.loot.AddSkillGrantModifier;

public final class LootModifierRegistry {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PMMOSkillBooks.MOD_ID);

    /** Lets datapacks add skill grants to existing loot tables; see {@link AddSkillGrantModifier}. */
    public static final RegistryObject<Codec<AddSkillGrantModifier>> ADD_SKILL_GRANT =
            LOOT_MODIFIERS.register("add_skill_grant", AddSkillGrantModifier.CODEC);

    private LootModifierRegistry() {}

    public static void register(IEventBus modEventBus) {
        LOOT_MODIFIERS.register(modEventBus);
    }
}
