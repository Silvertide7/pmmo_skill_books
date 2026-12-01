package net.silvertide.pmmo_skill_books.events;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.silvertide.pmmo_skill_books.data.ApplicationType;

/**
 * Public API, fired on NeoForge.EVENT_BUS. Cancelling {@link Pre} keeps the item and XP levels.
 * {@link #getApplicationValue()} is the amount actually granted, after capping at the skill's max level.
 */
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

    public static class Pre extends SkillGrantEvent implements ICancellableEvent {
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
