package net.silvertide.pmmo_skill_books.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.ApplicationType;
import net.silvertide.pmmo_skill_books.data.Color;
import net.silvertide.pmmo_skill_books.data.Rank;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;

import java.util.List;
import java.util.Locale;

/**
 * The creative tab: for every skill in {@link #DEFAULT_SKILLS}, four blue XP books and four black level books.
 * Modpacks make every other variant themselves with custom NBT.
 */
public final class TabRegistry {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PMMOSkillBooks.MOD_ID);

    private static final int FREE = -1;

    // Each skill needs lang keys for its book names: pmmo_skill_books.<rank>.<skill> (XP books) and
    // pmmo_skill_books.level.<rank>.<skill> (level books), for the plain, gold, emerald and diamond ranks.
    private static final List<String> DEFAULT_SKILLS = List.of(
            "magic", "slayer", "fishing", "combat", "alchemy", "mining", "engineering", "endurance",
            "building", "smithing", "swimming", "woodcutting", "gunslinging", "crafting", "excavation", "farming",
            "flying", "cooking", "agility", "sailing", "hunter", "archery", "taming");

    public static final RegistryObject<CreativeModeTab> SKILL_BOOKS_TAB = CREATIVE_MODE_TABS.register("skill_books",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ItemRegistry.SKILL_GRANT.get()))
                    .title(Component.translatable("creative_tab.skill_books"))
                    .displayItems((parameters, output) -> {
                        for (String skill : DEFAULT_SKILLS) {
                            addBook(output, skill, ApplicationType.XP, 1000, Rank.PLAIN, Color.BLUE);
                            addBook(output, skill, ApplicationType.XP, 5000, Rank.GOLD, Color.BLUE);
                            addBook(output, skill, ApplicationType.XP, 10000, Rank.EMERALD, Color.BLUE);
                            addBook(output, skill, ApplicationType.XP, 20000, Rank.DIAMOND, Color.BLUE);

                            addBook(output, skill, ApplicationType.LEVEL, 1, Rank.PLAIN, Color.BLACK);
                            addBook(output, skill, ApplicationType.LEVEL, 3, Rank.GOLD, Color.BLACK);
                            addBook(output, skill, ApplicationType.LEVEL, 5, Rank.EMERALD, Color.BLACK);
                            addBook(output, skill, ApplicationType.LEVEL, 10, Rank.DIAMOND, Color.BLACK);
                        }
                    })
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .build());

    private TabRegistry() {}

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }

    private static void addBook(CreativeModeTab.Output output, String skill, ApplicationType applicationType, long value, Rank rank, Color color) {
        String rankName = rank.name().toLowerCase(Locale.ROOT);
        String nameKey = applicationType == ApplicationType.LEVEL
                ? "pmmo_skill_books.level." + rankName + "." + skill
                : "pmmo_skill_books." + rankName + "." + skill;

        ItemStack book = new ItemStack(ItemRegistry.SKILL_GRANT.get());
        new SkillGrantData(nameKey, List.of(skill), applicationType, value, FREE, TextureType.SKILLBOOK, rank, color.rgb(TextureType.SKILLBOOK)).writeTo(book);
        output.accept(book);
    }
}
