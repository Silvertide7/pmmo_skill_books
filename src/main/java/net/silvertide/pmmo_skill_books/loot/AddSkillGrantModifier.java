package net.silvertide.pmmo_skill_books.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.registry.ItemRegistry;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Global loot modifier {@code pmmo_skill_books:add_skill_grant}: adds one skill grant to any loot whose conditions
 * pass, so datapacks can put books in existing loot tables without replacing them.
 * <pre>
 * {
 *   "type": "pmmo_skill_books:add_skill_grant",
 *   "conditions": [
 *     { "condition": "forge:loot_table_id", "loot_table_id": "minecraft:chests/simple_dungeon" },
 *     { "condition": "minecraft:random_chance", "chance": 0.25 }
 *   ],
 *   "skill_grant": { "skills": ["mining"], "application_type": "xp", "application_value": 5000, "rank": "gold" }
 * }
 * </pre>
 * {@code skill_grant} takes the same keys as the item's NBT. It's checked when the datapack loads, so a broken book
 * logs an error instead of dropping an unusable item.
 */
public class AddSkillGrantModifier extends LootModifier {
    private static final Codec<SkillGrantData> SKILL_GRANT_CODEC = CompoundTag.CODEC.flatXmap(
            tag -> SkillGrantData.fromTag(tag)
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Invalid skill_grant: " + SkillGrantData.describeInvalidTag(tag).getString())),
            data -> DataResult.success(data.toTag()));

    public static final Supplier<Codec<AddSkillGrantModifier>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(
            instance -> codecStart(instance)
                    .and(SKILL_GRANT_CODEC.fieldOf("skill_grant").forGetter(modifier -> modifier.skillGrant))
                    .apply(instance, AddSkillGrantModifier::new)));

    private final SkillGrantData skillGrant;

    public AddSkillGrantModifier(LootItemCondition[] conditions, SkillGrantData skillGrant) {
        super(conditions);
        this.skillGrant = skillGrant;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        ItemStack book = new ItemStack(ItemRegistry.SKILL_GRANT.get());
        skillGrant.writeTo(book);
        generatedLoot.add(book);
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
