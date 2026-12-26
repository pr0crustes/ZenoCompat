package zenocompat.client.gizmos;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 26.1's box gizmo: six filled faces and twelve edges. */
public record CuboidGizmo(AABB aabb, GizmoStyle style, boolean coloredCornerStroke) implements Gizmo {
    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        double x0 = aabb.minX, y0 = aabb.minY, z0 = aabb.minZ, x1 = aabb.maxX, y1 = aabb.maxY, z1 = aabb.maxZ;
        Vec3[] c = {
                new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), new Vec3(x0, y1, z0),
                new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1)};
        if (style.hasFill()) {
            int fill = style.multipliedFill(alphaMultiplier);
            int[][] faces = {{1, 2, 6, 5}, {0, 4, 7, 3}, {0, 3, 2, 1}, {4, 5, 6, 7}, {3, 7, 6, 2}, {0, 1, 5, 4}};
            for (int[] f : faces) primitives.addQuad(c[f[0]], c[f[1]], c[f[2]], c[f[3]], fill);
        }
        if (style.hasStroke()) {
            int stroke = style.multipliedStroke(alphaMultiplier);
            float width = style.strokeWidth();
            int[][] edges = {{0, 1}, {0, 3}, {0, 4}, {1, 2}, {2, 3}, {3, 7}, {7, 4}, {4, 5}, {5, 1}, {7, 6}, {5, 6}, {2, 6}};
            for (int i = 0; i < edges.length; i++) {
                int color = stroke;
                // The three edges from the minimum corner along x, y, z: tinted red, green, blue.
                if (coloredCornerStroke && i < 3) color = Gizmos.multiply(stroke, i == 0 ? 0xFFFF7777 : i == 1 ? 0xFF77FF77 : 0xFF7777FF);
                primitives.addLine(c[edges[i][0]], c[edges[i][1]], color, width);
            }
        }
    }
}
