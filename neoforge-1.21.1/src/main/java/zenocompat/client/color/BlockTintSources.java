package zenocompat.client.color;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** The constant tints of 26.1's {@code BlockTintSources}. */
public final class BlockTintSources {
    private BlockTintSources() {}

    public static BlockTintSource constant(int color) {
        return state -> color;
    }

    public static BlockTintSource constant(int colorInHand, int colorInWorld) {
        return new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return colorInHand;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return colorInWorld;
            }
        };
    }
}
