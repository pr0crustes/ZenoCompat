package zenocompat.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * The port tool's data pack converters against the 1.21.1 codecs. The Gradle task convertPortSamples runs
 * {@code port.py convert} over src/test/port-samples (26.1 files) and over every resources directory given with
 * {@code -Pport.data}; this test decodes the output. Ids of other mods are tolerated (see {@link DataPackChecker});
 * format errors and vanilla content that 1.21.1 lacks fail.
 */
class DataConversionTest {
    private static final Path ROOT = Path.of(System.getProperty("zenocompat.portSamples", "build/port-samples"));

    private static List<Path> outputs(boolean samples) throws IOException {
        if (!Files.isDirectory(ROOT)) {
            return List.of();
        }
        try (Stream<Path> dirs = Files.list(ROOT)) {
            return dirs.filter(d -> d.getFileName().toString().equals("0-samples") == samples).sorted().toList();
        }
    }

    @Test
    void samplesDecode() throws IOException {
        List<Path> dirs = outputs(true);
        assertEquals(1, dirs.size(), "convertPortSamples did not run: " + ROOT);
        DataPackChecker checker = new DataPackChecker();
        checker.check(dirs.get(0));
        System.out.println("port samples: " + checker.summary());
        assertTrue(checker.failures().isEmpty(), String.join("\n", checker.failures()));
        for (String kind : List.of("recipe", "advancement", "loot_table", "tags", "worldgen/configured_feature",
                "worldgen/placed_feature", "worldgen/noise_settings", "worldgen/biome", "dimension_type",
                "worldgen/structure_set", "damage_type", "dimension")) {
            assertTrue(checker.decoded(kind) > 0, "no sample decoded for " + kind + ": " + checker.summary());
        }
        assertEquals(0, checker.skipped(), "samples use only vanilla types: " + checker.summary());
        Path data = dirs.get(0).resolve("data/sample");
        for (String dropped : List.of("recipe/copper.json", "timeline/sample.json", "tags/timeline/sample.json")) {
            assertTrue(Files.notExists(data.resolve(dropped)), dropped + " should be dropped");
        }
    }

    /** The check is not vacuous: the 26.1 samples themselves fail where the formats differ. */
    @Test
    void unconvertedSamplesFail() throws IOException {
        DataPackChecker checker = new DataPackChecker();
        checker.check(Path.of(System.getProperty("zenocompat.portSamplesSource", "src/test/port-samples")));
        String failures = String.join("\n", checker.failures());
        for (String file : List.of("sample:recipe/shaped.json", "sample:recipe/shaped_custom.json", "sample:recipe/smelting.json",
                "sample:advancement/root.json", "sample:worldgen/configured_feature/blob.json",
                "sample:worldgen/configured_feature/tree.json", "sample:worldgen/configured_feature/disk.json",
                "sample:worldgen/noise_settings/height_surface.json", "sample:dimension_type/sample.json",
                "sample:worldgen/biome/sample.json", "sample:tags/item/sample.json")) {
            assertTrue(failures.contains(file), file + " should fail unconverted; failures:\n" + failures);
        }
    }

    /** Data of the mods given with -Pport.data. */
    @Test
    void portedDataDecodes() throws IOException {
        List<Path> dirs = outputs(false);
        Assumptions.assumeFalse(dirs.isEmpty(), "no -Pport.data");
        List<String> failures = new ArrayList<>();
        for (Path dir : dirs) {
            DataPackChecker checker = new DataPackChecker();
            checker.check(dir);
            System.out.println("port data " + dir.getFileName() + ": " + checker.summary());
            checker.skippedFiles().forEach((file, why) -> System.out.println("  skipped " + file + ": " + why));
            checker.failures().forEach(f -> failures.add(dir.getFileName() + ": " + f));
            checker.templateReport().forEach((file, missing) -> {
                if (!missing.isEmpty()) {
                    failures.add(dir.getFileName() + ": " + file + ": 1.21.1 lacks (loads as air or the default) " + missing);
                }
            });
        }
        assertTrue(failures.isEmpty(), failures.size() + " failures:\n" + String.join("\n", failures));
    }

    @Test
    void structureTemplatesUseOlderShapes() throws IOException {
        Path sample = ROOT.resolve("0-samples/data/sample/structure/house.nbt");
        CompoundTag nbt = NbtIo.readCompressed(sample, NbtAccounter.unlimitedHeap());
        assertEquals(3955, nbt.getInt("DataVersion"));
        ListTag palette = nbt.getList("palette", Tag.TAG_COMPOUND);
        assertTrue(palette.stream().anyMatch(t -> ((CompoundTag) t).getString("Name").equals("minecraft:chain")));
        CompoundTag zombie = nbt.getList("entities", Tag.TAG_COMPOUND).getCompound(0).getCompound("nbt");
        assertEquals("minecraft:iron_sword", zombie.getList("HandItems", Tag.TAG_COMPOUND).getCompound(0).getString("id"));
        assertEquals("minecraft:iron_helmet", zombie.getList("ArmorItems", Tag.TAG_COMPOUND).getCompound(3).getString("id"));
        assertEquals("{\"text\":\"Guard\"}", zombie.getString("CustomName"));
        CompoundTag sign = nbt.getList("blocks", Tag.TAG_COMPOUND).stream()
                .map(t -> (CompoundTag) t).filter(t -> t.contains("nbt")).findFirst().orElseThrow().getCompound("nbt");
        assertEquals("\"Keep out\"", sign.getCompound("front_text").getList("messages", Tag.TAG_STRING).getString(0));

        DataPackChecker checker = new DataPackChecker();
        checker.check(ROOT.resolve("0-samples"));
        assertTrue(checker.templateReport().containsKey("sample:structure/house.nbt"));
        assertEquals(List.of("minecraft:pale_oak_planks"), checker.templateReport().get("sample:structure/house.nbt"),
                "blocks 1.21.1 lacks are reported");
    }

    static JsonElement json(Path file) throws IOException {
        try (Reader r = Files.newBufferedReader(file)) {
            return JsonParser.parseReader(r);
        }
    }

    static Map<String, Integer> counter() {
        return new TreeMap<>();
    }
}
