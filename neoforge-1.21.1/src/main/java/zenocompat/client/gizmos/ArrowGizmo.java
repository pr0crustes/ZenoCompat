package zenocompat.client.gizmos;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 26.1's arrow gizmo: a line with four short barbs at its end. */
public record ArrowGizmo(Vec3 start, Vec3 end, int color, float width) implements Gizmo {
    public static final float DEFAULT_WIDTH = 2.5F;

    @Override
    public void emit(GizmoPrimitives primitives, float alphaMultiplier) {
        int argb = Gizmos.multiplyAlpha(color, alphaMultiplier);
        primitives.addLine(start, end, argb, width);
        Vector3f direction = end.subtract(start).toVector3f();
        if (direction.lengthSquared() < 1.0E-12F) return;
        Quaternionf rotation = new Quaternionf().rotationTo(new Vector3f(1, 0, 0), direction.normalize());
        float barb = (float) Mth.clamp(end.distanceTo(start) * 0.1, 0.1, 1.0);
        float[][] tips = {{-barb, barb, 0}, {-barb, 0, barb}, {-barb, -barb, 0}, {-barb, 0, -barb}};
        for (float[] tip : tips) {
            Vector3f offset = rotation.transform(tip[0], tip[1], tip[2], new Vector3f());
            primitives.addLine(end.add(offset.x, offset.y, offset.z), end, argb, width);
        }
    }
}
