package zenocompat.resources;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import java.io.IOException;
import java.io.Reader;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.conditions.ConditionalOps;

/**
 * 26.1's codec-based JSON reload listener (1.21.1 implementation): every file under the lister's directory is decoded
 * with the codec (NeoForge conditions honored); {@code apply} gets the decoded values by id.
 *
 * <p>The files are read while the listener prepares, but decoded when {@code apply} first looks at the map: a
 * condition on a tag can only be answered after the tags are loaded, which on 1.21.1 happens before the listeners
 * apply, not before they prepare.
 */
public abstract class SimpleJsonResourceReloadListener<T> extends SimplePreparableReloadListener<Map<ResourceLocation, T>> {
    private final Codec<T> codec;
    private final FileToIdConverter lister;

    protected SimpleJsonResourceReloadListener(Codec<T> codec, FileToIdConverter lister) {
        this.codec = codec;
        this.lister = lister;
    }

    @Override
    protected Map<ResourceLocation, T> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> raw = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, Resource> entry : lister.listMatchingResources(manager).entrySet()) {
            ResourceLocation location = entry.getKey();
            ResourceLocation id = lister.fileToId(location);
            try (Reader reader = entry.getValue().openAsReader()) {
                raw.put(id, JsonParser.parseReader(reader));
            } catch (IllegalArgumentException | IOException | JsonParseException e) {
                zenocompat.ZenoCompat.LOGGER.error("Couldn't parse data file '{}' from '{}'", id, location, e);
            }
        }
        return new Decoded<>(raw, codec, lister, this);
    }

    /** The files' values by id, decoded on first use. */
    private static final class Decoded<T> extends AbstractMap<ResourceLocation, T> {
        private final Map<ResourceLocation, JsonElement> raw;
        private final Codec<T> codec;
        private final FileToIdConverter lister;
        private final SimpleJsonResourceReloadListener<T> owner;
        private Map<ResourceLocation, T> values;

        Decoded(Map<ResourceLocation, JsonElement> raw, Codec<T> codec, FileToIdConverter lister, SimpleJsonResourceReloadListener<T> owner) {
            this.raw = raw;
            this.codec = codec;
            this.lister = lister;
            this.owner = owner;
        }

        @Override
        public synchronized Set<Entry<ResourceLocation, T>> entrySet() {
            if (values == null) {
                Map<ResourceLocation, T> result = new LinkedHashMap<>();
                DynamicOps<JsonElement> ops = owner.makeConditionalOps();
                var conditional = ConditionalOps.createConditionalCodec(codec);
                raw.forEach((id, json) -> conditional.parse(ops, json).ifSuccess(parsed -> {
                    if (parsed.isPresent()) result.put(id, parsed.get());
                }).ifError(error -> zenocompat.ZenoCompat.LOGGER.error("Couldn't parse data file '{}' from '{}': {}", id, lister.idToFile(id), error)));
                values = result;
            }
            return Collections.unmodifiableMap(values).entrySet();
        }
    }
}
