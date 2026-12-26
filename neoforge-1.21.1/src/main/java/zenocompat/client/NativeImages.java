package zenocompat.client;

import com.mojang.blaze3d.platform.NativeImage;

/** 26.1's ARGB pixel access of {@link NativeImage}, over 1.21.1's ABGR {@code getPixelRGBA}/{@code setPixelRGBA}. */
public final class NativeImages {
    private NativeImages() {}

    public static int getPixel(NativeImage image, int x, int y) {
        return swap(image.getPixelRGBA(x, y));
    }

    public static void setPixel(NativeImage image, int x, int y, int argb) {
        image.setPixelRGBA(x, y, swap(argb));
    }

    /** Swaps the red and blue channels: ARGB to ABGR and back. */
    public static int swap(int color) {
        return (color & 0xFF00FF00) | (color >> 16 & 0xFF) | (color & 0xFF) << 16;
    }
}
