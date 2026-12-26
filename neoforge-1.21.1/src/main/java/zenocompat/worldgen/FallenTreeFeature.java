package zenocompat.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/**
 * {@code zenocompat:fallen_tree}: a one block stump at the origin and, two or three blocks away in a random horizontal
 * direction, a log lying on the ground (the config's length minus two). The log is dropped when it would not fit
 * (blocked, or more than two blocks of its length over a gap). The stump is always placed, and the feature always
 * reports success.
 */
public final class FallenTreeFeature extends Feature<FallenTreeConfiguration> {
    private static final int MAX_FALL = 6;
    private static final int MAX_GAP = 2;

    public FallenTreeFeature() {
        super(FallenTreeConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<FallenTreeConfiguration> context) {
        FallenTreeConfiguration config = context.config();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        BlockPos stump = putLog(config, level, random, origin, Function.identity());
        decorate(level, random, Set.of(stump), config.stumpDecorators());

        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int length = config.logLength().sample(random) - 2;
        BlockPos.MutableBlockPos cursor = origin.relative(way, 2 + random.nextInt(2)).mutable();
        settle(level, cursor);
        if (fits(level, cursor, way, length)) {
            Set<BlockPos> placed = new HashSet<>();
            for (int i = 0; i < length; i++) {
                placed.add(putLog(config, level, random, cursor, state -> state.trySetValue(RotatedPillarBlock.AXIS, way.getAxis())));
                cursor.move(way);
            }
            decorate(level, random, placed, config.logDecorators());
        }
        return true;
    }

    /** Moves from just above {@code pos} down to the first free spot with solid ground below (at most {@value #MAX_FALL} blocks). */
    private static void settle(LevelAccessor level, BlockPos.MutableBlockPos pos) {
        pos.move(Direction.UP);
        for (int i = 0; i < MAX_FALL; i++) {
            if (TreeFeature.validTreePos(level, pos) && onGround(level, pos)) {
                return;
            }
            pos.move(Direction.DOWN);
        }
    }

    /** Checks {@code length} blocks from {@code start} along {@code way}; leaves {@code start} where it was. */
    private static boolean fits(LevelAccessor level, BlockPos.MutableBlockPos start, Direction way, int length) {
        int gap = 0;
        for (int i = 0; i < length; i++) {
            if (!TreeFeature.validTreePos(level, start)) {
                return false;
            }
            gap = onGround(level, start) ? 0 : gap + 1;
            if (gap > MAX_GAP) {
                return false;
            }
            start.move(way);
        }
        start.move(way.getOpposite(), length);
        return true;
    }

    private static boolean onGround(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos, Direction.UP);
    }

    private BlockPos putLog(FallenTreeConfiguration config, WorldGenLevel level, RandomSource random, BlockPos pos,
                            Function<BlockState, BlockState> orient) {
        level.setBlock(pos, orient.apply(config.trunkProvider().getState(random, pos)), 3);
        markAboveForPostProcessing(level, pos);
        return pos.immutable();
    }

    private static void decorate(WorldGenLevel level, RandomSource random, Set<BlockPos> logs, List<TreeDecorator> decorators) {
        if (decorators.isEmpty()) {
            return;
        }
        TreeDecorator.Context ctx = new TreeDecorator.Context(level, (pos, state) -> level.setBlock(pos, state, 19), random, logs, Set.of(), Set.of());
        decorators.forEach(d -> d.place(ctx));
    }
}
