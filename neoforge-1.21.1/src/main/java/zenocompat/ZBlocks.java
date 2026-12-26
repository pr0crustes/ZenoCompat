package zenocompat;

import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Vanilla block constructors whose arguments changed meaning since 1.21.1. */
public final class ZBlocks {
    private ZBlocks() {}

    /**
     * 26.1's {@code new AmethystClusterBlock(height, width, properties)}: the crystal's width in sixteenths. 1.21.1 takes
     * the margin to each side instead.
     */
    public static AmethystClusterBlock amethystCluster(float height, float width, BlockBehaviour.Properties properties) {
        return new AmethystClusterBlock(height, (16.0F - width) / 2.0F, properties);
    }
}
