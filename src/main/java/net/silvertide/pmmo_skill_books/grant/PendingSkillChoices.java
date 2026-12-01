package net.silvertide.pmmo_skill_books.grant;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

// The pick packet only counts if the player finished reading a book, and the server uses the stored book rather than
// anything the client sends.
public final class PendingSkillChoices {
    // Weak keys drop an entry along with its player object, so no logout cleanup is needed.
    private static final Map<ServerPlayer, ItemStack> BOOK_BY_PLAYER = new WeakHashMap<>();

    private PendingSkillChoices() {}

    public static void start(ServerPlayer player, ItemStack book) {
        BOOK_BY_PLAYER.put(player, book.copy());
    }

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
