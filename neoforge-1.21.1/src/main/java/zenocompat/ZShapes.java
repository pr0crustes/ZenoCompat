package zenocompat;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 26.1's shape helpers ({@code Block.column/cube/boxes}, {@code Shapes.rotateHorizontal/rotateAll/rotateAttachFace}), which
 * 1.21.1 does not have. Shapes are rotated box by box about the block center, with 26.1's block rotations: east is
 * north turned by Y 90 (x' = -z, z' = x), up is north turned by X 270 (y' = -z, z' = y), down by X 90.
 */
public final class ZShapes {
    private ZShapes() {}

    public static VoxelShape[] boxes(int endInclusive, IntFunction<VoxelShape> factory) {
        return IntStream.rangeClosed(0, endInclusive).mapToObj(factory).toArray(VoxelShape[]::new);
    }

    /** 26.1's {@code VoxelShape.move(Vec3)}. */
    public static VoxelShape move(VoxelShape shape, net.minecraft.world.phys.Vec3 by) {
        return shape.move(by.x, by.y, by.z);
    }

    public static VoxelShape cube(double size) {
        return cube(size, size, size);
    }

    public static VoxelShape cube(double sizeX, double sizeY, double sizeZ) {
        double halfY = sizeY / 2.0;
        return column(sizeX, sizeZ, 8.0 - halfY, 8.0 + halfY);
    }

    public static VoxelShape column(double sizeXZ, double minY, double maxY) {
        return column(sizeXZ, sizeXZ, minY, maxY);
    }

    public static VoxelShape column(double sizeX, double sizeZ, double minY, double maxY) {
        double halfX = sizeX / 2.0;
        double halfZ = sizeZ / 2.0;
        return Block.box(8.0 - halfX, minY, 8.0 - halfZ, 8.0 + halfX, maxY, 8.0 + halfZ);
    }

    public static Map<Direction, VoxelShape> rotateHorizontal(VoxelShape north) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) shapes.put(direction, horizontal(north, direction));
        return shapes;
    }

    public static Map<Direction, VoxelShape> rotateAll(VoxelShape north) {
        Map<Direction, VoxelShape> shapes = rotateHorizontal(north);
        shapes.put(Direction.UP, rotateX(north, true));
        shapes.put(Direction.DOWN, rotateX(north, false));
        return shapes;
    }

    /** Wall: the north shape turned to each side; floor: turned up first; ceiling: turned down and half a turn. */
    public static Map<AttachFace, Map<Direction, VoxelShape>> rotateAttachFace(VoxelShape north) {
        Map<AttachFace, Map<Direction, VoxelShape>> shapes = new EnumMap<>(AttachFace.class);
        shapes.put(AttachFace.WALL, rotateHorizontal(north));
        shapes.put(AttachFace.FLOOR, rotateHorizontal(rotateX(north, true)));
        shapes.put(AttachFace.CEILING, rotateHorizontal(horizontal(rotateX(north, false), Direction.SOUTH)));
        return shapes;
    }

    /** The north shape facing {@code direction}. */
    private static VoxelShape horizontal(VoxelShape north, Direction direction) {
        return transform(north, (b, out) -> {
            for (int i = 0; i < 2; i++) {
                double x = b[i * 3] - 0.5, z = b[i * 3 + 2] - 0.5;
                double nx, nz;
                switch (direction) {
                    case EAST -> { nx = -z; nz = x; }
                    case SOUTH -> { nx = -x; nz = -z; }
                    case WEST -> { nx = z; nz = -x; }
                    default -> { nx = x; nz = z; }
                }
                out[i * 3] = nx + 0.5;
                out[i * 3 + 1] = b[i * 3 + 1];
                out[i * 3 + 2] = nz + 0.5;
            }
        });
    }

    /** The north shape facing up ({@code up}) or down. */
    private static VoxelShape rotateX(VoxelShape north, boolean up) {
        return transform(north, (b, out) -> {
            for (int i = 0; i < 2; i++) {
                double y = b[i * 3 + 1] - 0.5, z = b[i * 3 + 2] - 0.5;
                out[i * 3] = b[i * 3];
                out[i * 3 + 1] = (up ? -z : z) + 0.5;
                out[i * 3 + 2] = (up ? y : -y) + 0.5;
            }
        });
    }

    private interface Corners {
        void map(double[] box, double[] out);
    }

    private static VoxelShape transform(VoxelShape shape, Corners corners) {
        VoxelShape[] result = {Shapes.empty()};
        shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
            double[] out = new double[6];
            corners.map(new double[] {x0, y0, z0, x1, y1, z1}, out);
            result[0] = Shapes.or(result[0], Shapes.box(Math.min(out[0], out[3]), Math.min(out[1], out[4]), Math.min(out[2], out[5]),
                    Math.max(out[0], out[3]), Math.max(out[1], out[4]), Math.max(out[2], out[5])));
        });
        return result[0].optimize();
    }
}
