package zenocompat.saveddata;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.jetbrains.annotations.Nullable;

/**
 * 26.1's saved data type: an id, a constructor and a codec (1.21.1 implementation). The data is stored in
 * {@code data/<namespace>_<path>.dat} ('/' in the path becomes '_'); classes extending 26.1's {@code SavedData} extend
 * {@link ZSavedData}, which writes itself with the codec.
 */
public record SavedDataType<T extends SavedData>(ResourceLocation id, Factory<T> factory, Factory<Codec<T>> codecFactory,
                                                 @Nullable DataFixTypes dataFixType) {
    public SavedDataType(ResourceLocation id, Supplier<T> constructor, Codec<T> codec, @Nullable DataFixTypes dataFixType) {
        this(id, ignored -> constructor.get(), ignored -> codec, dataFixType);
    }

    public SavedDataType(ResourceLocation id, Supplier<T> constructor, Codec<T> codec) {
        this(id, ignored -> constructor.get(), ignored -> codec, null);
    }

    public SavedDataType(ResourceLocation id, Factory<T> constructor, Factory<Codec<T>> codec) {
        this(id, constructor, codec, null);
    }

    public Supplier<T> constructor() {
        return () -> factory.create(null);
    }

    public Codec<T> codec() {
        return codecFactory.create(null);
    }

    /** The 1.21.1 file name of this data. */
    public String fileName() {
        return id.getNamespace() + "_" + id.getPath().replace('/', '_');
    }

    /** 26.1's {@code storage.computeIfAbsent(type)}. */
    public static <T extends SavedData> T computeIfAbsent(DimensionDataStorage storage, SavedDataType<T> type) {
        return storage.computeIfAbsent(factory(type), type.fileName());
    }

    /** 26.1's {@code storage.get(type)}. */
    @Nullable
    public static <T extends SavedData> T get(DimensionDataStorage storage, SavedDataType<T> type) {
        return storage.get(factory(type), type.fileName());
    }

    private static <T extends SavedData> SavedData.Factory<T> factory(SavedDataType<T> type) {
        return new SavedData.Factory<>(() -> ZSavedData.bind(type.constructor().get(), type),
                (tag, registries) -> ZSavedData.bind(ZSavedData.decode(type, tag, registries), type), type.dataFixType());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof SavedDataType<?> other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @FunctionalInterface
    public interface Factory<T> {
        T create(@Nullable ServerLevel level);
    }
}
