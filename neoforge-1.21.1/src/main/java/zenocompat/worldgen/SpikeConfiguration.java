package zenocompat.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Config of {@code zenocompat:spike}, the shape of 26.1's {@code minecraft:spike}.
 *
 * @param state      the block the spike is made of
 * @param canPlaceOn the block the spike must stand on (tested at the first non-air block under the origin)
 * @param canReplace blocks besides air that the spike may overwrite
 */
public record SpikeConfiguration(BlockState state, BlockPredicate canPlaceOn, BlockPredicate canReplace) implements FeatureConfiguration {
    public static final Codec<SpikeConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(SpikeConfiguration::state),
            BlockPredicate.CODEC.fieldOf("can_place_on").forGetter(SpikeConfiguration::canPlaceOn),
            BlockPredicate.CODEC.fieldOf("can_replace").forGetter(SpikeConfiguration::canReplace)
    ).apply(i, SpikeConfiguration::new));
}
