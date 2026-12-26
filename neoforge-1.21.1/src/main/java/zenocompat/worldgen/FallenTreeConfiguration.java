package zenocompat.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/**
 * Config of {@code zenocompat:fallen_tree}, the shape of 26.1's {@code minecraft:fallen_tree}.
 *
 * @param trunkProvider   the log block (its {@code axis} is set to the log's direction for the fallen part)
 * @param logLength       length of the whole fallen tree, 0 to 16; the stump and a gap take two of it
 * @param stumpDecorators decorators run on the stump
 * @param logDecorators   decorators run on the fallen log
 */
public record FallenTreeConfiguration(BlockStateProvider trunkProvider, IntProvider logLength,
                                      List<TreeDecorator> stumpDecorators, List<TreeDecorator> logDecorators) implements FeatureConfiguration {
    public static final Codec<FallenTreeConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockStateProvider.CODEC.fieldOf("trunk_provider").forGetter(FallenTreeConfiguration::trunkProvider),
            IntProvider.codec(0, 16).fieldOf("log_length").forGetter(FallenTreeConfiguration::logLength),
            TreeDecorator.CODEC.listOf().fieldOf("stump_decorators").forGetter(FallenTreeConfiguration::stumpDecorators),
            TreeDecorator.CODEC.listOf().fieldOf("log_decorators").forGetter(FallenTreeConfiguration::logDecorators)
    ).apply(i, FallenTreeConfiguration::new));
}
