package zenocompat.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import zenocompat.ZenoCompat;

/**
 * Worldgen feature types of 26.1 that 1.21.1 lacks, under the {@code zenocompat} namespace. The port tool maps
 * {@code minecraft:block_blob}, {@code minecraft:spike} and {@code minecraft:fallen_tree} to these, keeping the config.
 */
public final class ZFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ZenoCompat.MODID);

    public static final DeferredHolder<Feature<?>, BlobFeature> BLOCK_BLOB = FEATURES.register("block_blob", BlobFeature::new);
    public static final DeferredHolder<Feature<?>, SpikeFeature> SPIKE = FEATURES.register("spike", SpikeFeature::new);
    public static final DeferredHolder<Feature<?>, FallenTreeFeature> FALLEN_TREE = FEATURES.register("fallen_tree", FallenTreeFeature::new);

    private ZFeatures() {}

    public static void init(IEventBus modBus) {
        FEATURES.register(modBus);
    }
}
