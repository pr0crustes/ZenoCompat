package zenocompat.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * {@code zenocompat:spike}: a tapering spire of 7 to 10 blocks with a ragged edge, a mirrored root cone under it when it
 * is wide, and a pillar running down into whatever is below (as far as y = 51, like 26.1's). It stands on the first non-air block under the origin,
 * which {@code can_place_on} must accept.
 */
public final class SpikeFeature extends Feature<SpikeConfiguration> {
    /** 26.1's pillar stops above this height whatever the dimension's depth. */
    private static final int PILLAR_FLOOR = 50;

    public SpikeFeature() {
        super(SpikeConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<SpikeConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        SpikeConfiguration config = context.config();
        int floor = level.getMinBuildHeight() + 2;
        BlockPos base = context.origin();
        while (level.isEmptyBlock(base) && base.getY() > floor) {
            base = base.below();
        }
        if (!config.canPlaceOn().test(level, base)) {
            return false;
        }
        base = base.above(random.nextInt(4));
        int height = 7 + random.nextInt(4);
        int width = height / 4 + random.nextInt(2);
        if (width > 1 && random.nextInt(60) == 0) {
            base = base.above(10 + random.nextInt(30)); // rare spire lifted well above the ground
        }
        for (int layer = 0; layer < height; layer++) {
            float radius = (1.0F - (float) layer / height) * width;
            int reach = Mth.ceil(radius);
            for (int dx = -reach; dx <= reach; dx++) {
                float fx = Math.abs(dx) - 0.25F;
                for (int dz = -reach; dz <= reach; dz++) {
                    float fz = Math.abs(dz) - 0.25F;
                    boolean inside = (dx == 0 && dz == 0) || fx * fx + fz * fz <= radius * radius;
                    boolean rim = Math.abs(dx) == reach || Math.abs(dz) == reach;
                    if (!inside || (rim && random.nextFloat() > 0.75F)) {
                        continue;
                    }
                    fill(level, config, base.offset(dx, layer, dz));
                    if (layer != 0 && reach > 1) {
                        fill(level, config, base.offset(dx, -layer, dz));
                    }
                }
            }
        }
        int pillar = Mth.clamp(width - 1, 0, 1);
        for (int dx = -pillar; dx <= pillar; dx++) {
            for (int dz = -pillar; dz <= pillar; dz++) {
                sink(level, config, random, base.offset(dx, -1, dz), Math.abs(dx) == 1 && Math.abs(dz) == 1 ? random.nextInt(5) : 50);
            }
        }
        return true;
    }

    private void fill(WorldGenLevel level, SpikeConfiguration config, BlockPos pos) {
        if (level.getBlockState(pos).isAir() || config.canReplace().test(level, pos)) {
            setBlock(level, pos, config.state());
        }
    }

    /** A column down from {@code pos} through air and replaceable blocks, ending at the first other block or at {@link #PILLAR_FLOOR}; corners skip a few blocks now and then. */
    private void sink(WorldGenLevel level, SpikeConfiguration config, RandomSource random, BlockPos pos, int run) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        while (cursor.getY() > PILLAR_FLOOR) {
            BlockState there = level.getBlockState(cursor);
            if (!there.isAir() && !config.canReplace().test(level, cursor) && there != config.state()) {
                return;
            }
            setBlock(level, cursor, config.state());
            cursor.move(0, -1, 0);
            if (--run <= 0) {
                cursor.move(0, -(random.nextInt(5) + 1), 0);
                run = random.nextInt(5);
            }
        }
    }
}
