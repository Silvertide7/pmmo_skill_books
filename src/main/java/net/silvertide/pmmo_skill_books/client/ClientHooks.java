package net.silvertide.pmmo_skill_books.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pmmo_skill_books.data.SkillGrant;
import net.silvertide.pmmo_skill_books.gui.SkillGrantScreen;

// Call only from code that runs on the client, so a dedicated server never loads these client classes.
public final class ClientHooks {
    private ClientHooks() {}

    public static void openSkillGrantScreen(Player reader, SkillGrant grant) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == reader) {
            minecraft.setScreen(new SkillGrantScreen(grant));
        }
    }

    public static void closeSkillGrantScreen() {
        if (Minecraft.getInstance().screen instanceof SkillGrantScreen screen) {
            screen.onClose();
        }
    }
}
