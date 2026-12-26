package zenocompat.client.gizmos;

import java.util.OptionalDouble;
import net.minecraft.world.phys.Vec3;

/** 26.1's billboard text gizmo. */
public record TextGizmo(Vec3 pos, String text, TextGizmo.Style style) implements Gizmo {
    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        Style shown = alphaMultiplier < 1.0F ? new Style(Gizmos.multiplyAlpha(style.color, alphaMultiplier), style.scale, style.adjustLeft) : style;
        primitives.addText(pos, text, shown);
    }

    /** Color, scale (world units per 16 font pixels) and left alignment (empty = centered). */
    public record Style(int color, float scale, OptionalDouble adjustLeft) {
        public static final float DEFAULT_SCALE = 0.32F;

        public static Style whiteAndCentered() {
            return new Style(-1, DEFAULT_SCALE, OptionalDouble.empty());
        }

        public static Style forColorAndCentered(int argb) {
            return new Style(argb, DEFAULT_SCALE, OptionalDouble.empty());
        }

        public static Style forColor(int argb) {
            return new Style(argb, DEFAULT_SCALE, OptionalDouble.of(0.0));
        }

        public Style withScale(float scale) {
            return new Style(color, scale, adjustLeft);
        }

        public Style withLeftAlignment(float adjustLeft) {
            return new Style(color, scale, OptionalDouble.of(adjustLeft));
        }
    }
}
