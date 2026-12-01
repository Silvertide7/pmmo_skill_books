package net.silvertide.pmmo_skill_books.data;

/** How a skill grant changes the chosen PMMO skill. Stored lowercase in NBT: "level", "xp" or "set". */
public enum ApplicationType {
    /** Adds the value as skill levels. */
    LEVEL,
    /** Adds the value as PMMO skill XP. */
    XP,
    /** Sets the skill to the value as a level, up or down. */
    SET
}
