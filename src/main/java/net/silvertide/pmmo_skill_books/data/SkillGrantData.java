package net.silvertide.pmmo_skill_books.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.silvertide.pmmo_skill_books.registry.DataComponentRegistry;

import java.util.List;
import java.util.Optional;

// CODEC is the modpack-facing format and what saved worlds contain. It's lenient on purpose: if it failed to decode,
// Minecraft would drop the whole item, so what the item grants is only validated when it's used (grant()).
public record SkillGrantData(String nameKey, List<String> skills, String applicationType, long applicationValue,
                             int xpLevelCost, TextureType textureType, Rank rank, int color) {

    public static final Codec<SkillGrantData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            keyWithDefault("name", Codec.STRING, "").forGetter(SkillGrantData::nameKey),
            keyWithDefault("skills", Codec.STRING.listOf(), List.of()).forGetter(SkillGrantData::skills),
            keyWithDefault("application_type", Codec.STRING, "").forGetter(SkillGrantData::applicationType),
            keyWithDefault("application_value", Codec.LONG, 0L).forGetter(SkillGrantData::applicationValue),
            keyWithDefault("experience_cost", Codec.INT, 0).forGetter(SkillGrantData::xpLevelCost),
            keyWithDefault("texture_type", lenientEnum(TextureType.class, TextureType.SKILLBOOK), TextureType.SKILLBOOK)
                    .forGetter(SkillGrantData::textureType),
            keyWithDefault("rank", lenientEnum(Rank.class, Rank.PLAIN), Rank.PLAIN).forGetter(SkillGrantData::rank),
            // A color name means different RGB on books and insignias, so it's parsed with the texture type.
            keyWithDefault("color", Codec.STRING, "blue").forGetter(data -> Color.write(data.color(), data.textureType()))
    ).apply(instance, (nameKey, skills, applicationType, applicationValue, xpLevelCost, textureType, rank, color) ->
            new SkillGrantData(nameKey, skills, applicationType, applicationValue, xpLevelCost, textureType, rank,
                    Color.parse(color, textureType))));

    public static final StreamCodec<ByteBuf, SkillGrantData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private static final int RGB_MASK = 0xFFFFFF;

    public SkillGrantData {
        skills = List.copyOf(skills);
        // Alpha bits would be written as an 8-digit hex, which reads back as the default color.
        color &= RGB_MASK;
    }

    public static Optional<SkillGrantData> of(ItemStack stack) {
        return Optional.ofNullable(stack.get(DataComponentRegistry.SKILL_GRANT_DATA));
    }

    public void writeTo(ItemStack stack) {
        stack.set(DataComponentRegistry.SKILL_GRANT_DATA, this);
    }

    public Optional<SkillGrant> grant() {
        Optional<ApplicationType> parsedType = EnumNames.parse(ApplicationType.class, applicationType);
        if (skills.isEmpty() || parsedType.isEmpty() || applicationValue <= 0) {
            return Optional.empty();
        }
        return Optional.of(new SkillGrant(skills, parsedType.get(), applicationValue, xpLevelCost));
    }

    public Component describeProblem() {
        if (skills.isEmpty()) {
            return Component.translatable("pmmo_skill_books.message.no_skill_specified");
        }
        if (applicationType.isEmpty()) {
            return Component.translatable("pmmo_skill_books.message.no_application_type");
        }
        if (EnumNames.parse(ApplicationType.class, applicationType).isEmpty()) {
            return Component.translatable("pmmo_skill_books.message.wrong_application_type");
        }
        return Component.translatable("pmmo_skill_books.message.value_zero_or_less");
    }

    // Unlike optionalFieldOf(key, default), this always writes the key: older versions of the mod require every key.
    private static <T> MapCodec<T> keyWithDefault(String key, Codec<T> codec, T fallback) {
        return codec.optionalFieldOf(key).xmap(value -> value.orElse(fallback), Optional::of);
    }

    private static <E extends Enum<E>> Codec<E> lenientEnum(Class<E> enumClass, E fallback) {
        return Codec.STRING.xmap(name -> EnumNames.parse(enumClass, name).orElse(fallback), EnumNames::write);
    }
}
