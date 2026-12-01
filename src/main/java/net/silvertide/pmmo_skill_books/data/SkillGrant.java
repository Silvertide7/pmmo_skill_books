package net.silvertide.pmmo_skill_books.data;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

public record SkillGrant(List<String> skills, ApplicationType applicationType, long applicationValue, int xpLevelCost) {

    public static Optional<SkillGrant> of(ItemStack stack) {
        return SkillGrantData.of(stack).flatMap(SkillGrantData::grant);
    }

    public boolean offersChoice() {
        return skills.size() > 1;
    }
}
