package zenocompat.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * {@code zenocompat:block_blob}: a small lump (three overlapping rounded cubes, each drifting down and sideways from
 * the last) that rests on blocks accepted by {@code can_place_on}. Unlike 1.21.1's {@code forest_rock} the ground is
 * any block predicate.
 */
public final class BlobFeature extends Feature<BlockBlobConfiguration> {
    public BlobFeature() {
        super(BlockBlobConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockBlobConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockBlobConfiguration config = context.config();
        int floor = level.getMinBuildHeight() + 3;
        // sink until the block below is acceptable ground
        BlockPos.MutableBlockPos centre = context.origin().mutable();
        while (centre.getY() > floor && !config.canPlaceOn().test(level, centre.below())) {
            centre.move(0, -1, 0);
        }
        if (centre.getY() <= floor) {
            return false;
        }
        for (int lump = 0; lump < 3; lump++) {
            int rx = random.nextInt(2);
            int ry = random.nextInt(2);
            int rz = random.nextInt(2);
            float radius = (rx + ry + rz) / 3.0F + 0.5F;
            double limit = radius * radius;
            for (int dx = -rx; dx <= rx; dx++) {
                for (int dy = -ry; dy <= ry; dy++) {
                    for (int dz = -rz; dz <= rz; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= limit) {
                            level.setBlock(centre.offset(dx, dy, dz), config.state(), 3);
                        }
                    }
                }
            }
            centre.move(random.nextInt(2) - 1, -random.nextInt(2), random.nextInt(2) - 1);
        }
        return true;
    }
}
