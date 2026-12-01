package net.silvertide.pmmo_skill_books.data;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;

// Each hex is fitted to the pre-colored art the name used to select. Old books were darker than old insignias (and
// the black book was grey), so the four names that had book art have a separate book hex.
public enum Color {
    TEAL(0x56AE99),
    ORANGE(0xFF8A4B),
    LIGHT_PURPLE(0xE7B6FF),
    WHITE(0xE0E0E0),
    GREEN(0x41B151, 0x105E19),
    RED(0xA52633),
    BLUE(0x2890FF, 0x20448B),
    YELLOW(0xFFFF86),
    LIGHT_GREEN(0x80FF94),
    BLACK(0x272626, 0x474747),
    PINK(0xFF87FF),
    PURPLE(0xA07CCD, 0x70338D),
    LIGHT_BLUE(0x5EC0FF);

    private static final Color FALLBACK = BLUE;

    private final int insigniaRgb;
    private final int skillBookRgb;

    Color(int rgb) {
        this(rgb, rgb);
    }

    Color(int insigniaRgb, int skillBookRgb) {
        this.insigniaRgb = insigniaRgb;
        this.skillBookRgb = skillBookRgb;
    }

    public int rgb(TextureType textureType) {
        return textureType == TextureType.INSIGNIA ? insigniaRgb : skillBookRgb;
    }

    public static int parse(String value, TextureType textureType) {
        String hexDigits = value.startsWith("#") ? value.substring(1) : "";
        // Checked digit by digit because Integer.parseInt would also accept a sign, like "#-12345".
        if (hexDigits.length() == 6 && hexDigits.chars().allMatch(HexFormat::isHexDigit)) {
            return HexFormat.fromHexDigits(hexDigits);
        }
        return EnumNames.parse(Color.class, value).orElse(FALLBACK).rgb(textureType);
    }

    public static String write(int rgb, TextureType textureType) {
        return byRgb(rgb, textureType).map(EnumNames::write).orElseGet(() -> "#" + HexFormat.of().toHexDigits(rgb, 6));
    }

    private static Optional<Color> byRgb(int rgb, TextureType textureType) {
        return Arrays.stream(values()).filter(color -> color.rgb(textureType) == rgb).findFirst();
    }
}
