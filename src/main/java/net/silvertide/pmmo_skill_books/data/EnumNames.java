package net.silvertide.pmmo_skill_books.data;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public final class EnumNames {
    private EnumNames() {}

    // equalsIgnoreCase is locale-independent; toUpperCase() would turn "insignia" into "İNSİGNİA" on Turkish systems.
    public static <E extends Enum<E>> Optional<E> parse(Class<E> enumClass, String name) {
        return Arrays.stream(enumClass.getEnumConstants())
                .filter(constant -> constant.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public static String write(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT);
    }
}
