package zenocompat;

import net.minecraft.util.FastColor;

/** Color helpers of 26.1's {@code ARGB} that 1.21.1's {@code FastColor.ARGB32} lacks. */
public final class ZColors {
    private ZColors() {}

    /** Scales the red, green and blue channels of an ARGB color by one factor, keeping alpha. */
    public static int scaleRGB(int color, float scale) {
        return scaleRGB(color, scale, scale, scale);
    }

    public static int scaleRGB(int color, float scaleR, float scaleG, float scaleB) {
        return FastColor.ARGB32.color(FastColor.ARGB32.alpha(color),
                clamp((int) (FastColor.ARGB32.red(color) * scaleR)),
                clamp((int) (FastColor.ARGB32.green(color) * scaleG)),
                clamp((int) (FastColor.ARGB32.blue(color) * scaleB)));
    }

    /** Scales by {@code scale / 255}. */
    public static int scaleRGB(int color, int scale) {
        return FastColor.ARGB32.color(FastColor.ARGB32.alpha(color),
                clamp(FastColor.ARGB32.red(color) * scale / 255),
                clamp(FastColor.ARGB32.green(color) * scale / 255),
                clamp(FastColor.ARGB32.blue(color) * scale / 255));
    }

    public static float redFloat(int color) {
        return FastColor.ARGB32.red(color) / 255.0F;
    }

    public static float greenFloat(int color) {
        return FastColor.ARGB32.green(color) / 255.0F;
    }

    public static float blueFloat(int color) {
        return FastColor.ARGB32.blue(color) / 255.0F;
    }

    public static float alphaFloat(int color) {
        return FastColor.ARGB32.alpha(color) / 255.0F;
    }

    /** An ARGB color from channels in 0..1. */
    public static int colorFromFloat(float alpha, float red, float green, float blue) {
        return FastColor.ARGB32.color(clamp(Math.round(alpha * 255.0F)), clamp(Math.round(red * 255.0F)),
                clamp(Math.round(green * 255.0F)), clamp(Math.round(blue * 255.0F)));
    }

    private static int clamp(int channel) {
        return Math.max(0, Math.min(255, channel));
    }
}
