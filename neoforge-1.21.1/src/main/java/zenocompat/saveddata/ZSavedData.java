package zenocompat.saveddata;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Base of 26.1-shaped saved data: 26.1 writes saved data with its type's codec, 1.21.1 asks the object for a tag.
 * The type is attached when {@link SavedDataType#computeIfAbsent} creates or loads the object.
 */
public abstract class ZSavedData extends SavedData {
    /**
     * 26.1 files hold the codec's output under {@code data}, whatever tag it is; a 1.21.1 file is the compound itself, so
     * a codec that encodes a list or a number keeps it under this key.
     */
    static final String WRAPPED = "zenocompat:value";

    @Nullable
    private SavedDataType<?> type;

    static <T extends SavedData> T bind(T data, SavedDataType<T> type) {
        if (data instanceof ZSavedData z) z.type = type;
        return data;
    }

    static <T extends SavedData> T decode(SavedDataType<T> type, CompoundTag tag, HolderLookup.Provider registries) {
        Tag value = tag.size() == 1 && tag.contains(WRAPPED) ? tag.get(WRAPPED) : tag;
        return type.codec().parse(registries.createSerializationContext(NbtOps.INSTANCE), value)
                .resultOrPartial(error -> zenocompat.ZenoCompat.LOGGER.error("Could not load {}: {}", type.id(), error))
                .orElseGet(() -> type.constructor().get());
    }

    @Override
    @SuppressWarnings("unchecked")
    public final CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (type == null) throw new IllegalStateException(getClass().getName() + " was not created through its SavedDataType");
        Codec<ZSavedData> codec = (Codec<ZSavedData>) (Codec<?>) type.codec();
        Tag encoded = codec.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this).getOrThrow();
        if (encoded instanceof CompoundTag compound) {
            tag.merge(compound);
        } else {
            tag.put(WRAPPED, encoded);
        }
        return tag;
    }
}
