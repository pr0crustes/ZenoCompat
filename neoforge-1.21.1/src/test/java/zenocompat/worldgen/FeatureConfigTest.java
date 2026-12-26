package zenocompat.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The configs take the JSON shapes of 26.1's features of the same names. */
class FeatureConfigTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final RegistryOps<JsonElement> OPS = RegistryOps.create(JsonOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));

    private static <C extends FeatureConfiguration> C decode(Codec<C> codec, String json) {
        JsonElement tree = JsonParser.parseString(json);
        C config = codec.parse(OPS, tree).getOrThrow(IllegalStateException::new);
        // encoding gives back the same data
        JsonElement back = codec.encodeStart(OPS, config).getOrThrow(IllegalStateException::new);
        assertEquals(codec.encodeStart(OPS, codec.parse(OPS, back).getOrThrow(IllegalStateException::new)).getOrThrow(IllegalStateException::new), back);
        return config;
    }

    @Test
    void spike() {
        SpikeConfiguration c = decode(SpikeConfiguration.CODEC, """
                {"state":{"Name":"minecraft:packed_ice"},
                 "can_place_on":{"type":"minecraft:matching_blocks","blocks":["minecraft:snow_block"]},
                 "can_replace":{"type":"minecraft:matching_block_tag","tag":"minecraft:air"}}""");
        assertEquals(Blocks.PACKED_ICE.defaultBlockState(), c.state());
    }

    @Test
    void spikeNeedsAllFields() {
        String json = "{\"state\":{\"Name\":\"minecraft:stone\"},\"can_place_on\":{\"type\":\"minecraft:solid\"}}";
        assertTrue(SpikeConfiguration.CODEC.parse(OPS, JsonParser.parseString(json)).error().isPresent());
    }

    @Test
    void blockBlob() {
        BlockBlobConfiguration c = decode(BlockBlobConfiguration.CODEC, """
                {"state":{"Name":"minecraft:mossy_cobblestone"},"can_place_on":{"type":"minecraft:solid"}}""");
        assertEquals(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), c.state());
        assertTrue(BlockBlobConfiguration.CODEC.parse(OPS, JsonParser.parseString("{\"state\":{\"Name\":\"minecraft:stone\"}}")).error().isPresent());
    }

    @Test
    void fallenTree() {
        FallenTreeConfiguration c = decode(FallenTreeConfiguration.CODEC, """
                {"log_decorators":[],"stump_decorators":[],
                 "log_length":{"type":"minecraft:uniform","min_inclusive":4,"max_inclusive":7},
                 "trunk_provider":{"type":"minecraft:simple_state_provider","state":{"Name":"minecraft:oak_log","Properties":{"axis":"y"}}}}""");
        assertTrue(c.logDecorators().isEmpty() && c.stumpDecorators().isEmpty());
        assertEquals(4, c.logLength().getMinValue());
        assertEquals(7, c.logLength().getMaxValue());
    }

    @Test
    void fallenTreeLengthIsLimitedTo16() {
        String json = """
                {"log_decorators":[],"stump_decorators":[],"log_length":17,
                 "trunk_provider":{"type":"minecraft:simple_state_provider","state":{"Name":"minecraft:oak_log"}}}""";
        assertTrue(FallenTreeConfiguration.CODEC.parse(OPS, JsonParser.parseString(json)).error().isPresent());
    }
}
