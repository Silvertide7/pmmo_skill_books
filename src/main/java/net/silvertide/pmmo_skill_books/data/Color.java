package net.silvertide.pmmo_skill_books.data;

import java.util.Arrays;
import java.util.Optional;

/**
 * Named colors for a skill grant's texture. In NBT the color is either one of these names (lowercase) or a hex
 * color like "#3d90fb". Each name's hex is a least-squares fit of the tinted overlay to the pre-colored art these
 * names used to select, so old NBT looks as close as a single tint can get.
 * <p>
 * Tinted textures use the RGB value directly; pre-colored art needs one of these names, see
 * {@code SkillGrantModelProperty}.
 */
public enum Color {
    TEAL(0x56AE99),
    ORANGE(0xFF8A4B),
    LIGHT_PURPLE(0xE7B6FF),
    WHITE(0xE0E0E0),
    GREEN(0x41B151),
    RED(0xA52633),
    BLUE(0x2890FF),
    YELLOW(0xFFFF86),
    LIGHT_GREEN(0x80FF94),
    BLACK(0x272626),
    PINK(0xFF87FF),
    PURPLE(0xA07CCD),
    LIGHT_BLUE(0x5EC0FF);

    private final int rgb;

    Color(int rgb) {
        this.rgb = rgb;
    }

    public int rgb() {
        return rgb;
    }

    /** The named color with exactly this RGB value, if there is one. */
    public static Optional<Color> byRgb(int rgb) {
        return Arrays.stream(values()).filter(color -> color.rgb == rgb).findFirst();
    }
}
