package net.silvertide.pmmo_skill_books.grant;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Server side: the multi-skill book each player has finished reading and can now pick a skill from.
 * <p>
 * The player's pick arrives later as a packet. Requiring an entry here stops a modified client from sending
 * that packet without reading the book first, and the server uses the stored book instead of trusting the client.
 */
public final class PendingSkillChoices {
    // ponytail: weak keys drop a player's entry along with their player object, so no logout cleanup is needed.
    private static final Map<ServerPlayer, ItemStack> BOOK_BY_PLAYER = new WeakHashMap<>();

    private PendingSkillChoices() {}

    public static void start(ServerPlayer player, ItemStack book) {
        BOOK_BY_PLAYER.put(player, book);
    }

    /** The book the player finished reading, if they still hold it in either hand. */
    public static Optional<ItemStack> findHeldBook(ServerPlayer player) {
        ItemStack book = BOOK_BY_PLAYER.get(player);
        if (book == null) {
            return Optional.empty();
        }

        for (ItemStack heldStack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
            if (ItemStack.matches(heldStack, book)) {
                return Optional.of(heldStack);
            }
        }
        return Optional.empty();
    }

    public static void finish(ServerPlayer player) {
        BOOK_BY_PLAYER.remove(player);
    }
}
