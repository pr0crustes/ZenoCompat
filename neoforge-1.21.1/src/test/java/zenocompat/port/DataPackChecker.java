package zenocompat.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;

/**
 * Decodes a converted resources directory with the 1.21.1 codecs.
 *
 * <p>Ids outside the minecraft namespace belong to mods that are not loaded here. Data registry references to them
 * (features, biomes, structures, tags) resolve to empty holders. Built-in registries cannot be widened, so an
 * unknown item, block or entity id is replaced by a vanilla one and the file decoded again; an unknown type (a mod's
 * feature, trigger, loot function...) is replaced by a vanilla object of the same kind when one does the same job in
 * the format, else the file is skipped. Ids in the minecraft namespace must exist on 1.21.1, and so must the
 * minecraft tags that files name.
 */
final class DataPackChecker {
    private static final Pattern UNKNOWN = Pattern.compile(
            "Unknown registry key in ResourceKey\\[minecraft:root / ([a-z0-9_.:/-]+)]: ([a-z0-9_.-]+:[a-z0-9_./-]+)");
    private static final Pattern UNKNOWN_COMPONENT = Pattern.compile("No component with type: '([a-z0-9_.-]+:[a-z0-9_./-]+)'");
    private static final Pattern DATA = Pattern.compile("data/([^/]+)/(.+)\\.(json|nbt)");
    private static final Map<String, String> SUBSTITUTES = Map.ofEntries(
            Map.entry("minecraft:item", "minecraft:stone"), Map.entry("minecraft:block", "minecraft:stone"),
            Map.entry("minecraft:fluid", "minecraft:water"), Map.entry("minecraft:entity_type", "minecraft:pig"),
            Map.entry("minecraft:mob_effect", "minecraft:speed"), Map.entry("minecraft:potion", "minecraft:water"),
            Map.entry("minecraft:sound_event", "minecraft:block.stone.break"),
            Map.entry("minecraft:attribute", "minecraft:generic.armor"),
            Map.entry("minecraft:particle_type", "minecraft:flame"),
            Map.entry("minecraft:block_entity_type", "minecraft:chest"),
            Map.entry("minecraft:villager_profession", "minecraft:farmer"),
            Map.entry("minecraft:stat_type", "minecraft:mined"));
    /** Vanilla objects standing in for a mod's type, by the registry of the type. */
    private static final Map<String, String> NEUTRAL = Map.ofEntries(
            Map.entry("minecraft:worldgen/feature", "{\"type\":\"minecraft:no_op\",\"config\":{}}"),
            Map.entry("minecraft:worldgen/placement_modifier_type", "{\"type\":\"minecraft:biome\"}"),
            Map.entry("minecraft:worldgen/density_function_type", "0.0"),
            Map.entry("minecraft:worldgen/biome_source", "{\"type\":\"minecraft:fixed\",\"biome\":\"minecraft:plains\"}"),
            Map.entry("minecraft:worldgen/structure_placement",
                    "{\"type\":\"minecraft:random_spread\",\"spacing\":10,\"separation\":5,\"salt\":1}"),
            Map.entry("minecraft:loot_pool_entry_type", "{\"type\":\"minecraft:empty\"}"),
            Map.entry("minecraft:loot_function_type", "{\"function\":\"minecraft:explosion_decay\"}"),
            Map.entry("minecraft:loot_condition_type", "{\"condition\":\"minecraft:survives_explosion\"}"),
            Map.entry("minecraft:trigger_type", "{\"trigger\":\"minecraft:impossible\"}"),
            Map.entry("neoforge:ingredient_serializer", "{\"item\":\"minecraft:stone\"}"),
            Map.entry("neoforge:fluid_ingredient_type", "{\"fluid\":\"minecraft:water\"}"),
            Map.entry("neoforge:condition_codecs", "{\"type\":\"neoforge:true\"}"));

    private final HolderLookup.Provider vanilla = VanillaRegistries.createLookup();
    private final VanillaPackResources vanillaPack = ServerPacksSource.createVanillaPackSource();
    private final Map<String, Codec<?>> registryCodecs = new HashMap<>();
    private final Map<String, ResourceKey<? extends Registry<?>>> tagRegistries = new HashMap<>();
    private final Set<TagKey<?>> referencedTags = new HashSet<>();
    private final RegistryOps<JsonElement> ops;
    private final Map<String, Integer> decoded = new TreeMap<>();
    private final Map<String, String> skipped = new TreeMap<>();
    private final Map<String, List<String>> templates = new TreeMap<>();
    private final List<String> failures = new ArrayList<>();
    private int unchecked;
    private Path root;

    DataPackChecker() {
        Stream.concat(DataPackRegistriesHooks.getDataPackRegistries().stream(), RegistryDataLoader.DIMENSION_REGISTRIES.stream())
                .forEach(data -> registryCodecs.put(Registries.elementsDirPath(data.key()), data.elementCodec()));
        BuiltInRegistries.REGISTRY.registryKeySet().forEach(k -> tagRegistries.put(Registries.tagsDirPath(k), k));
        vanilla.listRegistries().forEach(k -> tagRegistries.put(Registries.tagsDirPath(k), k));
        ops = RegistryOps.create(JsonOps.INSTANCE, new LenientLookup());
    }

    void check(Path dir) throws IOException {
        root = dir;
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String rel = dir.relativize(file).toString().replace('\\', '/');
                Matcher m = DATA.matcher(rel);
                if (!m.matches()) {
                    continue;
                }
                String name = m.group(1) + ":" + m.group(2) + "." + m.group(3);
                try {
                    if (m.group(3).equals("nbt")) {
                        template(name, file);
                    } else {
                        file(name, m.group(2), DataConversionTest.json(file));
                    }
                } catch (RuntimeException e) {
                    failures.add(name + ": " + e);
                }
            }
        }
        for (TagKey<?> tag : referencedTags) {
            if (tag.location().getNamespace().equals("minecraft") && !tagExists(tag.registry(), tag.location())) {
                failures.add("a file names #" + tag.location() + " (" + tag.registry().location() + "), which 1.21.1 lacks");
            }
        }
    }

    private void file(String name, String path, JsonElement json) {
        String dir = path.substring(0, path.lastIndexOf('/'));
        if (path.startsWith("tags/")) {
            tagFile(name, path, json);
            return;
        }
        String kind = dir;   // the longest directory prefix that names a registry
        while (!registryCodecs.containsKey(kind) && kind.contains("/")) {
            kind = kind.substring(0, kind.lastIndexOf('/'));
        }
        Codec<?> codec = switch (kind) {
            case "recipe" -> Recipe.CODEC;
            case "advancement" -> Advancement.CODEC;
            case "loot_table" -> LootTable.DIRECT_CODEC;
            default -> registryCodecs.get(kind);
        };
        if (codec == null) {
            unchecked++;
            return;
        }
        if (json.isJsonObject() && json.getAsJsonObject().has(ConditionalOps.DEFAULT_CONDITIONS_KEY)) {
            JsonElement conditions = json.getAsJsonObject().remove(ConditionalOps.DEFAULT_CONDITIONS_KEY);
            if (!decode(name + " (conditions)", ICondition.LIST_CODEC, conditions)) {
                return;
            }
        }
        if (decode(name, codec, json)) {
            decoded.merge(kind, 1, Integer::sum);
        }
    }

    /** Decodes json, replacing other mods' ids until it decodes or fails for another reason. */
    private boolean decode(String name, Codec<?> codec, JsonElement json) {
        Set<String> seen = new HashSet<>();
        for (int attempt = 0; attempt < 64; attempt++) {
            DataResult<?> result = codec.parse(ops, json);
            Optional<? extends DataResult.Error<?>> error = result.error();
            if (error.isEmpty()) {
                return true;
            }
            String message = error.get().message();
            Map<String, String> unknown = new java.util.LinkedHashMap<>();   // id -> registry
            for (Matcher m = UNKNOWN.matcher(message); m.find(); ) {
                unknown.put(m.group(2), m.group(1));
            }
            for (Matcher m = UNKNOWN_COMPONENT.matcher(message); m.find(); ) {
                unknown.put(m.group(1), "minecraft:data_component_type");
            }
            boolean replaced = false;
            for (Map.Entry<String, String> u : unknown.entrySet()) {
                String registry = u.getValue(), id = u.getKey();
                if (!seen.add(registry + " " + id)) {
                    failures.add(name + ": " + id + " (" + registry + ") stays after replacing it: " + message);
                    return false;
                }
                if (id.startsWith("minecraft:")) {
                    failures.add(name + ": 1.21.1 has no " + registry + " " + id);
                    return false;
                }
                if (registry.equals("minecraft:data_component_type")) {
                    removeKeys(json, id);
                } else if (SUBSTITUTES.containsKey(registry)) {
                    replaceIds(json, id, SUBSTITUTES.get(registry), registry.equals("minecraft:block"));
                } else if (NEUTRAL.containsKey(registry)) {
                    json = replaceObjects(json, id, JsonParser.parseString(NEUTRAL.get(registry)));
                } else {
                    skipped.put(name, "type " + id + " (" + registry + ")");
                    return false;
                }
                replaced = true;
            }
            if (!replaced) {
                failures.add(name + ": " + message);
                return false;
            }
        }
        failures.add(name + ": too many unknown ids");
        return false;
    }

    private void tagFile(String name, String path, JsonElement json) {
        String dir = path.substring(0, path.lastIndexOf('/'));
        ResourceKey<? extends Registry<?>> registry = null;
        for (String d = dir; d.contains("/"); d = d.substring(0, d.lastIndexOf('/'))) {
            if (tagRegistries.containsKey(d)) {
                registry = tagRegistries.get(d);
                break;
            }
        }
        DataResult<TagFile> result = TagFile.CODEC.parse(JsonOps.INSTANCE, json);
        if (result.error().isPresent()) {
            failures.add(name + ": " + result.error().get().message());
            return;
        }
        decoded.merge("tags", 1, Integer::sum);
        if (registry == null) {
            return;   // a registry 1.21.1 does not have: the converter should have dropped it
        }
        ResourceKey<? extends Registry<?>> key = registry;
        for (TagEntry entry : result.getOrThrow().entries()) {
            if (entry.getId().getNamespace().equals("minecraft")
                    && !entry.verifyIfPresent(id -> elementExists(key, id), id -> tagExists(key, id))) {
                failures.add(name + ": required entry " + entry + " does not exist on 1.21.1");
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private boolean elementExists(ResourceKey<? extends Registry<?>> registry, ResourceLocation id) {
        Registry<?> builtIn = BuiltInRegistries.REGISTRY.get(registry.location());
        if (builtIn != null) {
            return builtIn.containsKey(id);
        }
        return vanilla.lookup((ResourceKey) registry).flatMap(l -> ((HolderLookup.RegistryLookup) l).get(ResourceKey.create((ResourceKey) registry, id))).isPresent();
    }

    private boolean tagExists(ResourceKey<? extends Registry<?>> registry, ResourceLocation id) {
        String path = Registries.tagsDirPath(registry) + "/" + id.getPath() + ".json";
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path);
        return vanillaPack.getResource(PackType.SERVER_DATA, file) != null
                || Files.exists(root.resolve("data/" + id.getNamespace() + "/" + path));
    }

    /** Structure templates: block ids and properties that 1.21.1 does not have (they would load as air). */
    private void template(String name, Path file) throws IOException {
        CompoundTag nbt = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
        List<String> missing = new ArrayList<>();
        List<CompoundTag> states = new ArrayList<>();
        nbt.getList("palette", Tag.TAG_COMPOUND).forEach(t -> states.add((CompoundTag) t));
        nbt.getList("palettes", Tag.TAG_LIST).forEach(l -> ((net.minecraft.nbt.ListTag) l).forEach(t -> states.add((CompoundTag) t)));
        for (CompoundTag state : states) {
            ResourceLocation id = ResourceLocation.parse(state.getString("Name"));
            if (!id.getNamespace().equals("minecraft")) {
                continue;
            }
            Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block == null) {
                if (!missing.contains(id.toString())) {
                    missing.add(id.toString());
                }
                continue;
            }
            CompoundTag properties = state.getCompound("Properties");
            for (String key : properties.getAllKeys()) {
                Property<?> property = block.getStateDefinition().getProperty(key);
                if (property == null || property.getValue(properties.getString(key)).isEmpty()) {
                    missing.add(id + "[" + key + "=" + properties.getString(key) + "]");
                }
            }
        }
        templates.put(name, missing);
        decoded.merge("structure", 1, Integer::sum);
    }

    // ------------------------------------------------------------ JSON edits

    private static void replaceIds(JsonElement node, String id, String substitute, boolean block) {
        if (node.isJsonObject()) {
            JsonObject o = node.getAsJsonObject();
            boolean here = false;
            for (String key : List.copyOf(o.keySet())) {
                JsonElement v = o.get(key);
                if (block && key.equals("feature") && isString(v, id)) {
                    continue;   // a placed feature naming its feature, which shares the block's name
                }
                if (isString(v, id)) {
                    o.addProperty(key, substitute);
                    here |= block || key.equals("block") || key.equals("Name");   // a block id, maybe also an item
                } else {
                    replaceIds(v, id, substitute, block);
                }
            }
            if (here) {   // the mod block's state properties do not apply to the substitute
                o.remove("Properties");
                o.remove("properties");
            }
        } else if (node.isJsonArray()) {
            JsonArray a = node.getAsJsonArray();
            for (int i = 0; i < a.size(); i++) {
                if (isString(a.get(i), id)) {
                    a.set(i, new JsonPrimitive(substitute));
                } else {
                    replaceIds(a.get(i), id, substitute, block);
                }
            }
        }
    }

    private static void removeKeys(JsonElement node, String id) {
        if (node.isJsonObject()) {
            node.getAsJsonObject().remove(id);
            node.getAsJsonObject().remove("!" + id);
            node.getAsJsonObject().entrySet().forEach(e -> removeKeys(e.getValue(), id));
        } else if (node.isJsonArray()) {
            JsonArray a = node.getAsJsonArray();
            for (int i = a.size() - 1; i >= 0; i--) {
                if (isString(a.get(i), id) || isString(a.get(i), "!" + id)) {
                    a.remove(i);   // a component type in a list (copy_components)
                } else {
                    removeKeys(a.get(i), id);
                }
            }
        }
    }

    /** Replaces every object that names the type id with a copy of replacement. */
    private static JsonElement replaceObjects(JsonElement node, String id, JsonElement replacement) {
        if (node.isJsonObject()) {
            JsonObject o = node.getAsJsonObject();
            if (o.entrySet().stream().anyMatch(e -> isString(e.getValue(), id))) {
                return replacement.deepCopy();
            }
            for (String key : List.copyOf(o.keySet())) {
                o.add(key, replaceObjects(o.get(key), id, replacement));
            }
        } else if (node.isJsonArray()) {
            JsonArray a = node.getAsJsonArray();
            for (int i = 0; i < a.size(); i++) {
                a.set(i, replaceObjects(a.get(i), id, replacement));
            }
        }
        return node;
    }

    private static boolean isString(JsonElement e, String value) {
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() && e.getAsString().equals(value);
    }

    // ------------------------------------------------------------ results

    int decoded(String kind) {
        return decoded.getOrDefault(kind, 0);
    }

    int skipped() {
        return skipped.size();
    }

    Map<String, String> skippedFiles() {
        return skipped;
    }

    List<String> failures() {
        return failures;
    }

    Map<String, List<String>> templateReport() {
        return templates;
    }

    String summary() {
        return "decoded " + decoded + ", skipped " + skipped.size() + " (mod types), not checked " + unchecked
                + ", failures " + failures.size();
    }

    // ------------------------------------------------------------ lenient registry access

    /** Vanilla registries, where ids of other namespaces resolve to unbound holders and every tag exists. */
    private final class LenientLookup implements RegistryOps.RegistryInfoLookup {
        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
            Optional<HolderLookup.RegistryLookup<T>> found = vanilla.lookup(key);
            if (found.isEmpty()) {
                Registry<T> builtIn = (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
                if (builtIn == null) {
                    return Optional.empty();
                }
                found = Optional.of(builtIn.asLookup());
            }
            HolderLookup.RegistryLookup<T> lookup = found.get();
            return Optional.of(new RegistryOps.RegistryInfo<>(lookup, new Lenient<>(lookup), lookup.registryLifecycle()));
        }
    }

    private final class Lenient<T> implements HolderGetter<T> {
        private final HolderLookup.RegistryLookup<T> lookup;

        Lenient(HolderLookup.RegistryLookup<T> lookup) {
            this.lookup = lookup;
        }

        @Override
        public Optional<Holder.Reference<T>> get(ResourceKey<T> key) {
            Optional<Holder.Reference<T>> found = lookup.get(key);
            if (found.isPresent() || key.location().getNamespace().equals("minecraft")) {
                return found;
            }
            return Optional.of(Holder.Reference.createStandAlone((HolderOwner<T>) lookup, key));
        }

        @Override
        public Optional<HolderSet.Named<T>> get(TagKey<T> tag) {
            referencedTags.add(tag);
            return Optional.of(lookup.get(tag).orElseGet(() -> HolderSet.emptyNamed(lookup, tag)));
        }
    }
}
