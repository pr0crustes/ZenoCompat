package zenocompat.client.gizmos;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** 26.1's quad gizmo. */
public record RectGizmo(Vec3 a, Vec3 b, Vec3 c, Vec3 d, GizmoStyle style) implements Gizmo {
    /** The face of the box between two corners. */
    public static RectGizmo fromCuboidFace(Vec3 cornerA, Vec3 cornerB, Direction face, GizmoStyle style) {
        double ax = cornerA.x, ay = cornerA.y, az = cornerA.z, bx = cornerB.x, by = cornerB.y, bz = cornerB.z;
        return switch (face) {
            case DOWN -> new RectGizmo(new Vec3(ax, ay, az), new Vec3(bx, ay, az), new Vec3(bx, ay, bz), new Vec3(ax, ay, bz), style);
            case UP -> new RectGizmo(new Vec3(ax, by, az), new Vec3(ax, by, bz), new Vec3(bx, by, bz), new Vec3(bx, by, az), style);
            case NORTH -> new RectGizmo(new Vec3(ax, ay, az), new Vec3(ax, by, az), new Vec3(bx, by, az), new Vec3(bx, ay, az), style);
            case SOUTH -> new RectGizmo(new Vec3(ax, ay, bz), new Vec3(bx, ay, bz), new Vec3(bx, by, bz), new Vec3(ax, by, bz), style);
            case WEST -> new RectGizmo(new Vec3(ax, ay, az), new Vec3(ax, ay, bz), new Vec3(ax, by, bz), new Vec3(ax, by, az), style);
            case EAST -> new RectGizmo(new Vec3(bx, ay, az), new Vec3(bx, by, az), new Vec3(bx, by, bz), new Vec3(bx, ay, bz), style);
        };
    }

    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        if (style.hasFill()) primitives.addQuad(a, b, c, d, style.multipliedFill(alphaMultiplier));
        if (style.hasStroke()) {
            int color = style.multipliedStroke(alphaMultiplier);
            primitives.addLine(a, b, color, style.strokeWidth());
            primitives.addLine(b, c, color, style.strokeWidth());
            primitives.addLine(c, d, color, style.strokeWidth());
            primitives.addLine(d, a, color, style.strokeWidth());
        }
    }
}
