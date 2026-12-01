package net.silvertide.pmmo_skill_books.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.gui.SkillGrantScreen;

/**
 * Client-only actions that common code needs. Only call these through DistExecutor, so a dedicated server never
 * loads the client classes they use.
 */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openSkillGrantScreen(Player reader, SkillGrantData book) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == reader) {
            minecraft.setScreen(new SkillGrantScreen(book));
        }
    }

    public static void closeSkillGrantScreen() {
        if (Minecraft.getInstance().screen instanceof SkillGrantScreen screen) {
            screen.onClose();
        }
    }
}
