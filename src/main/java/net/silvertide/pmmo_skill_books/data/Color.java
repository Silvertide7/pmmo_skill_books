package net.silvertide.pmmo_skill_books.data;

import java.util.Arrays;
import java.util.Optional;

/**
 * Named colors for a skill grant's texture. In NBT the color is either one of these names (lowercase) or a hex
 * color like "#3d90fb".
 * <p>
 * Each name's hex is a least-squares fit of the tinted overlay to the pre-colored art the name used to select, so old
 * NBT looks as close as a single tint can get. The old books were darker than the old insignias (and the black book
 * was grey), so the four names that had book art have a separate book hex.
 */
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

    /** The named color with exactly this RGB value on this texture type, if there is one. */
    public static Optional<Color> byRgb(int rgb, TextureType textureType) {
        return Arrays.stream(values()).filter(color -> color.rgb(textureType) == rgb).findFirst();
    }
}
