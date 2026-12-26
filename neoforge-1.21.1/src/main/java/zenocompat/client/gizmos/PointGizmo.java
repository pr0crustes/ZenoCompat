package zenocompat.client.gizmos;

import net.minecraft.world.phys.Vec3;

/** 26.1's point gizmo. */
public record PointGizmo(Vec3 pos, int color, float size) implements Gizmo {
    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        primitives.addPoint(pos, Gizmos.multiplyAlpha(color, alphaMultiplier), size);
    }
}
