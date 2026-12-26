package zenocompat.client.gizmos;

import net.minecraft.world.phys.Vec3;

/** 26.1's horizontal circle gizmo (20 segments). */
public record CircleGizmo(Vec3 pos, float radius, GizmoStyle style) implements Gizmo {
    private static final int SEGMENTS = 20;

    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        if (!style.hasStroke() && !style.hasFill()) return;
        Vec3[] points = new Vec3[SEGMENTS + 1];
        for (int i = 0; i < SEGMENTS; i++) {
            double theta = i * (2 * Math.PI / SEGMENTS);
            points[i] = pos.add(radius * Math.cos(theta), 0.0, radius * Math.sin(theta));
        }
        points[SEGMENTS] = points[0];
        if (style.hasFill()) primitives.addTriangleFan(points, style.multipliedFill(alphaMultiplier));
        if (style.hasStroke()) {
            int color = style.multipliedStroke(alphaMultiplier);
            for (int i = 0; i < SEGMENTS; i++) primitives.addLine(points[i], points[i + 1], color, style.strokeWidth());
        }
    }
}
