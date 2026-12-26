package zenocompat.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Config of {@code zenocompat:block_blob}, the shape of 26.1's {@code minecraft:block_blob}.
 *
 * @param state      the block the blob is made of
 * @param canPlaceOn the block the blob must rest on (tested on the block under the blob's centre)
 */
public record BlockBlobConfiguration(BlockState state, BlockPredicate canPlaceOn) implements FeatureConfiguration {
    public static final Codec<BlockBlobConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(BlockBlobConfiguration::state),
            BlockPredicate.CODEC.fieldOf("can_place_on").forGetter(BlockBlobConfiguration::canPlaceOn)
    ).apply(i, BlockBlobConfiguration::new));
}
