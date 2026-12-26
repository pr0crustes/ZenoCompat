package zenocompat;

import org.jetbrains.annotations.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;

/** Direction queries whose 1.21.1 shape differs from 26.1's. */
public final class Directions {
    private Directions() {}

    /** 26.1's {@code Direction.getNearest(x, y, z, orElse)}: the axis with the strictly largest magnitude, else {@code orElse}. */
    @Nullable
    public static Direction getNearest(int x, int y, int z, @Nullable Direction orElse) {
        int absX = Math.abs(x), absY = Math.abs(y), absZ = Math.abs(z);
        if (absX > absZ && absX > absY) return x < 0 ? Direction.WEST : Direction.EAST;
        if (absZ > absX && absZ > absY) return z < 0 ? Direction.NORTH : Direction.SOUTH;
        if (absY > absX && absY > absZ) return y < 0 ? Direction.DOWN : Direction.UP;
        return orElse;
    }

    @Nullable
    public static Direction getNearest(Vec3i vec, @Nullable Direction orElse) {
        return getNearest(vec.getX(), vec.getY(), vec.getZ(), orElse);
    }
}
