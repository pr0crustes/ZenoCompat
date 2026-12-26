package zenocompat.client.gizmos;

import net.minecraft.world.phys.Vec3;

/** 26.1's line gizmo. */
public record LineGizmo(Vec3 start, Vec3 end, int color, float width) implements Gizmo {
    public static final float DEFAULT_WIDTH = 3.0F;

    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        primitives.addLine(start, end, Gizmos.multiplyAlpha(color, alphaMultiplier), width);
    }
}
