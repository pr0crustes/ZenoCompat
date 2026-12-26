package zenocompat.client.gizmos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 26.1's gizmos: debug shapes added from client code and drawn in the world. On 1.21.1 {@link GizmoRenderer} collects
 * the gizmos added during a client tick (shown until the next tick, as on 26.1) and during a frame (shown in that
 * frame), and draws them after the level. Adding a gizmo outside a tick or a frame throws, as on 26.1.
 */
public class Gizmos {
    private static final ThreadLocal<@Nullable GizmoCollector> COLLECTOR = new ThreadLocal<>();

    private Gizmos() {}

    public static TemporaryCollection withCollector(GizmoCollector collector) {
        TemporaryCollection result = new TemporaryCollection();
        COLLECTOR.set(collector);
        return result;
    }

    public static GizmoProperties addGizmo(Gizmo gizmo) {
        GizmoCollector collector = COLLECTOR.get();
        if (collector == null) throw new IllegalStateException("Gizmos cannot be created here! No GizmoCollector has been registered.");
        return collector.add(gizmo);
    }

    public static GizmoProperties cuboid(AABB aabb, GizmoStyle style) {
        return cuboid(aabb, style, false);
    }

    public static GizmoProperties cuboid(AABB aabb, GizmoStyle style, boolean coloredCorner) {
        return addGizmo(new CuboidGizmo(aabb, style, coloredCorner));
    }

    public static GizmoProperties cuboid(BlockPos blockPos, GizmoStyle style) {
        return cuboid(new AABB(blockPos), style);
    }

    public static GizmoProperties cuboid(BlockPos blockPos, float padding, GizmoStyle style) {
        return cuboid(new AABB(blockPos).inflate(padding), style);
    }

    public static GizmoProperties circle(Vec3 pos, float radius, GizmoStyle style) {
        return addGizmo(new CircleGizmo(pos, radius, style));
    }

    public static GizmoProperties line(Vec3 start, Vec3 end, int argb) {
        return addGizmo(new LineGizmo(start, end, argb, LineGizmo.DEFAULT_WIDTH));
    }

    public static GizmoProperties line(Vec3 start, Vec3 end, int argb, float width) {
        return addGizmo(new LineGizmo(start, end, argb, width));
    }

    public static GizmoProperties arrow(Vec3 start, Vec3 end, int argb) {
        return addGizmo(new ArrowGizmo(start, end, argb, ArrowGizmo.DEFAULT_WIDTH));
    }

    public static GizmoProperties arrow(Vec3 start, Vec3 end, int argb, float width) {
        return addGizmo(new ArrowGizmo(start, end, argb, width));
    }

    public static GizmoProperties rect(Vec3 cuboidCornerA, Vec3 cuboidCornerB, Direction face, GizmoStyle style) {
        return addGizmo(RectGizmo.fromCuboidFace(cuboidCornerA, cuboidCornerB, face, style));
    }

    public static GizmoProperties rect(Vec3 cornerA, Vec3 cornerB, Vec3 cornerC, Vec3 cornerD, GizmoStyle style) {
        return addGizmo(new RectGizmo(cornerA, cornerB, cornerC, cornerD, style));
    }

    public static GizmoProperties point(Vec3 position, int argb, float size) {
        return addGizmo(new PointGizmo(position, argb, size));
    }

    public static GizmoProperties billboardTextOverBlock(String text, BlockPos pos, int row, int color, float scale) {
        GizmoProperties properties = billboardText(text, Vec3.atLowerCornerWithOffset(pos, 0.5, 1.3 + row * 0.2, 0.5),
                TextGizmo.Style.forColorAndCentered(color).withScale(scale));
        properties.setAlwaysOnTop();
        return properties;
    }

    public static GizmoProperties billboardTextOverMob(Entity entity, int row, String text, int color, float scale) {
        Vec3 pos = new Vec3(entity.getBlockX() + 0.5, entity.getY() + 2.4 + row * 0.25, entity.getBlockZ() + 0.5);
        GizmoProperties properties = billboardText(text, pos, TextGizmo.Style.forColor(color).withScale(scale).withLeftAlignment(0.5F));
        properties.setAlwaysOnTop();
        return properties;
    }

    public static GizmoProperties billboardText(String name, Vec3 pos, TextGizmo.Style style) {
        return addGizmo(new TextGizmo(pos, name, style));
    }

    static int multiplyAlpha(int argb, float factor) {
        if (factor >= 1.0F) return argb;
        int alpha = Math.round((argb >>> 24) * Math.max(0.0F, factor));
        return alpha << 24 | argb & 0xFFFFFF;
    }

    static int multiply(int a, int b) {
        int alpha = (a >>> 24) * (b >>> 24) / 255;
        int red = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
        int green = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
        int blue = (a & 0xFF) * (b & 0xFF) / 255;
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    public static class TemporaryCollection implements AutoCloseable {
        private final @Nullable GizmoCollector old = COLLECTOR.get();
        private boolean closed;

        private TemporaryCollection() {}

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                COLLECTOR.set(old);
            }
        }
    }
}
