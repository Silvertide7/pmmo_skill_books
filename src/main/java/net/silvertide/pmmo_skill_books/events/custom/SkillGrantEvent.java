package net.silvertide.pmmo_skill_books.events.custom;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;
import net.silvertide.pmmo_skill_books.data.ApplicationType;

/**
 * Fired on the Forge event bus (MinecraftForge.EVENT_BUS) before and after a {@link Player} is granted
 * a skill by a skill grant item.<br>
 * <br>
 * {@link Pre} is cancelable: cancelling it stops the grant, and the item and XP levels are not consumed.<br>
 * {@link Post} is not cancelable.<br>
 * <br>
 * {@link #getApplicationValue()} is the amount actually granted: LEVEL and SET amounts are capped at the skill's
 * max level, so it can be lower than the value on the book.<br>
 * <br>
 * This event does not have a result.
 **/
public abstract class SkillGrantEvent extends PlayerEvent {
    private final String skill;
    private final ApplicationType applicationType;
    private final long applicationValue;

    protected SkillGrantEvent(Player player, String skill, ApplicationType applicationType, long applicationValue) {
        super(player);
        this.skill = skill;
        this.applicationType = applicationType;
        this.applicationValue = applicationValue;
    }

    public String getSkill() { return this.skill; }
    public ApplicationType getApplicationType() { return this.applicationType; }
    public long getApplicationValue() { return this.applicationValue; }

    @Cancelable
    public static class Pre extends SkillGrantEvent {
        public Pre(Player player, String skill, ApplicationType applicationType, long applicationValue) {
            super(player, skill, applicationType, applicationValue);
        }
    }

    public static class Post extends SkillGrantEvent {
        public Post(Player player, String skill, ApplicationType applicationType, long applicationValue) {
            super(player, skill, applicationType, applicationValue);
        }
    }
}
