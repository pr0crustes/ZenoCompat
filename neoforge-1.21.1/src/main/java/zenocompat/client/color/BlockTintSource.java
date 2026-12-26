package zenocompat.client.color;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * 26.1's tint of one tint index of a block. Registered through {@link BlockTintSourcesEvent}, which turns a list of
 * them into a 1.21.1 {@code BlockColor} (list index = tint index). 1.21.1 has no separate terrain particle tint, and
 * {@link #relevantProperties} is not used (1.21.1 asks for the color every time a section is meshed).
 */
public interface BlockTintSource {
    int color(BlockState state);

    default int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return color(state);
    }

    default int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return colorInWorld(state, level, pos);
    }

    default Set<Property<?>> relevantProperties() {
        return Set.of();
    }
}
