package net.silvertide.pmmo_skill_books.data;

import java.util.Arrays;
import java.util.Optional;

/**
 * Named colors for a skill grant's texture. In NBT the color is either one of these names (lowercase) or a hex
 * color like "#3d90fb". Tinted textures use the RGB value directly; pre-colored art needs one of these names,
 * see {@code SkillGrantModelProperty}.
 */
public enum Color {
    TEAL(0x66B2A5),
    ORANGE(0xF98E5A),
    LIGHT_PURPLE(0xDFBBFC),
    WHITE(0xE5E5E5),
    GREEN(0x53B761),
    RED(0xB0372E),
    BLUE(0x3D90FB),
    YELLOW(0xFBF498),
    LIGHT_GREEN(0x91F9A0),
    BLACK(0x2F2E2E),
    PINK(0xF79DF5),
    PURPLE(0xA083C9),
    LIGHT_BLUE(0x6ABFF5);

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
