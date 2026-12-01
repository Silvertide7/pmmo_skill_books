package net.silvertide.pmmo_skill_books.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.ApplicationType;
import net.silvertide.pmmo_skill_books.data.Color;
import net.silvertide.pmmo_skill_books.data.EnumNames;
import net.silvertide.pmmo_skill_books.data.Rank;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.data.TextureType;

import java.util.List;

public final class TabRegistry {
    private static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PMMOSkillBooks.MOD_ID);

    private static final int FREE = 0;

    // Each skill needs lang keys pmmo_skill_books.<rank>.<skill> and pmmo_skill_books.level.<rank>.<skill>.
    private static final List<String> DEFAULT_SKILLS = List.of(
            "magic", "slayer", "fishing", "combat", "alchemy", "mining", "engineering", "endurance",
            "building", "smithing", "swimming", "woodcutting", "gunslinging", "crafting", "excavation", "farming",
            "flying", "cooking", "agility", "sailing", "hunter", "archery", "taming");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SKILL_BOOKS_TAB = CREATIVE_MODE_TABS.register("skill_book_tab",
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
        String rankName = EnumNames.write(rank);
        String nameKey = applicationType == ApplicationType.LEVEL
                ? "pmmo_skill_books.level." + rankName + "." + skill
                : "pmmo_skill_books." + rankName + "." + skill;

        ItemStack book = new ItemStack(ItemRegistry.SKILL_GRANT.get());
        new SkillGrantData(nameKey, List.of(skill), EnumNames.write(applicationType), value, FREE,
                TextureType.SKILLBOOK, rank, color.rgb(TextureType.SKILLBOOK)).writeTo(book);
        output.accept(book);
    }
}
