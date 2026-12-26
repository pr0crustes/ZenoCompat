package zenocompat.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/** {@link ValueInput} / {@link ValueOutput} over a {@link CompoundTag}, with registry-aware codecs (1.21.1). */
public final class TagValueIO {
    private static final Logger LOGGER = LogUtils.getLogger();

    private TagValueIO() {}

    public static ValueInput input(CompoundTag tag, HolderLookup.Provider lookup) {
        return new Input(tag, lookup);
    }

    public static ValueOutput output(CompoundTag tag, HolderLookup.Provider lookup) {
        return new Output(tag, lookup);
    }

    /** The tag under an input made here (for 1.21.1 helpers that need the tag itself). */
    public static CompoundTag tagOf(ValueInput input) {
        if (input instanceof Input i) return i.tag();
        throw new IllegalArgumentException("not a tag-backed value input: " + input);
    }

    /** The tag under an output made here (for 1.21.1 helpers that need the tag itself). */
    public static CompoundTag tagOf(ValueOutput output) {
        if (output instanceof Output o) return o.tag();
        if (output instanceof TagValueOutput t) return t.buildResult();
        throw new IllegalArgumentException("not a tag-backed value output: " + output);
    }

    public static HolderLookup.Provider lookupOf(ValueOutput output) {
        if (output instanceof Output o) return o.lookup();
        if (output instanceof TagValueOutput t) return t.lookup();
        throw new IllegalArgumentException("not a tag-backed value output: " + output);
    }

    private static DynamicOps<Tag> ops(HolderLookup.Provider lookup) {
        return lookup.createSerializationContext(NbtOps.INSTANCE);
    }

    private record Input(CompoundTag tag, HolderLookup.Provider lookup) implements ValueInput {
        @Override
        public <T> Optional<T> read(String name, Codec<T> codec) {
            Tag value = tag.get(name);
            if (value == null) return Optional.empty();
            return codec.parse(ops(lookup), value).resultOrPartial(e -> LOGGER.warn("Could not read '{}': {}", name, e));
        }

        @Override
        public Optional<ValueInput> child(String name) {
            return tag.contains(name, Tag.TAG_COMPOUND) ? Optional.of(new Input(tag.getCompound(name), lookup)) : Optional.empty();
        }

        @Override
        public ValueInput childOrEmpty(String name) {
            return new Input(tag.getCompound(name), lookup);
        }

        @Override
        public Optional<ValueInputList> childrenList(String name) {
            return tag.contains(name, Tag.TAG_LIST) ? Optional.of(childrenListOrEmpty(name)) : Optional.empty();
        }

        @Override
        public ValueInputList childrenListOrEmpty(String name) {
            List<ValueInput> children = new ArrayList<>();
            for (Tag entry : tag.getList(name, Tag.TAG_COMPOUND)) children.add(new Input((CompoundTag) entry, lookup));
            return new ValueInputList() {
                @Override
                public boolean isEmpty() {
                    return children.isEmpty();
                }

                @Override
                public Stream<ValueInput> stream() {
                    return children.stream();
                }

                @Override
                public Iterator<ValueInput> iterator() {
                    return children.iterator();
                }
            };
        }

        @Override
        public <T> Optional<TypedInputList<T>> list(String name, Codec<T> codec) {
            return tag.contains(name, Tag.TAG_LIST) ? Optional.of(listOrEmpty(name, codec)) : Optional.empty();
        }

        @Override
        public <T> TypedInputList<T> listOrEmpty(String name, Codec<T> codec) {
            List<T> values = new ArrayList<>();
            Tag raw = tag.get(name);
            if (raw instanceof ListTag list) {
                for (Tag entry : list) codec.parse(ops(lookup), entry).resultOrPartial(e -> LOGGER.warn("Bad entry in '{}': {}", name, e)).ifPresent(values::add);
            }
            return new TypedInputList<>() {
                @Override
                public boolean isEmpty() {
                    return values.isEmpty();
                }

                @Override
                public Stream<T> stream() {
                    return values.stream();
                }

                @Override
                public Iterator<T> iterator() {
                    return values.iterator();
                }
            };
        }

        private boolean number(String name) {
            return tag.contains(name, Tag.TAG_ANY_NUMERIC);
        }

        @Override
        public boolean getBooleanOr(String name, boolean defaultValue) {
            return number(name) ? tag.getBoolean(name) : defaultValue;
        }

        @Override
        public byte getByteOr(String name, byte defaultValue) {
            return number(name) ? tag.getByte(name) : defaultValue;
        }

        @Override
        public int getShortOr(String name, short defaultValue) {
            return number(name) ? tag.getShort(name) : defaultValue;
        }

        @Override
        public Optional<Integer> getInt(String name) {
            return number(name) ? Optional.of(tag.getInt(name)) : Optional.empty();
        }

        @Override
        public int getIntOr(String name, int defaultValue) {
            return number(name) ? tag.getInt(name) : defaultValue;
        }

        @Override
        public long getLongOr(String name, long defaultValue) {
            return number(name) ? tag.getLong(name) : defaultValue;
        }

        @Override
        public Optional<Long> getLong(String name) {
            return number(name) ? Optional.of(tag.getLong(name)) : Optional.empty();
        }

        @Override
        public float getFloatOr(String name, float defaultValue) {
            return number(name) ? tag.getFloat(name) : defaultValue;
        }

        @Override
        public double getDoubleOr(String name, double defaultValue) {
            return number(name) ? tag.getDouble(name) : defaultValue;
        }

        @Override
        public Optional<String> getString(String name) {
            return tag.contains(name, Tag.TAG_STRING) ? Optional.of(tag.getString(name)) : Optional.empty();
        }

        @Override
        public String getStringOr(String name, String defaultValue) {
            return tag.contains(name, Tag.TAG_STRING) ? tag.getString(name) : defaultValue;
        }

        @Override
        public Optional<int[]> getIntArray(String name) {
            return tag.contains(name, Tag.TAG_INT_ARRAY) ? Optional.of(tag.getIntArray(name)) : Optional.empty();
        }
    }

    private record Output(CompoundTag tag, HolderLookup.Provider lookup) implements ValueOutput {
        @Override
        public <T> void store(String name, Codec<T> codec, T value) {
            codec.encodeStart(ops(lookup), value).resultOrPartial(e -> LOGGER.warn("Could not save '{}': {}", name, e)).ifPresent(t -> tag.put(name, t));
        }

        @Override
        public <T> void storeNullable(String name, Codec<T> codec, @Nullable T value) {
            if (value != null) store(name, codec, value);
        }

        @Override
        public void putBoolean(String name, boolean value) {
            tag.putBoolean(name, value);
        }

        @Override
        public void putByte(String name, byte value) {
            tag.putByte(name, value);
        }

        @Override
        public void putShort(String name, short value) {
            tag.putShort(name, value);
        }

        @Override
        public void putInt(String name, int value) {
            tag.putInt(name, value);
        }

        @Override
        public void putLong(String name, long value) {
            tag.putLong(name, value);
        }

        @Override
        public void putFloat(String name, float value) {
            tag.putFloat(name, value);
        }

        @Override
        public void putDouble(String name, double value) {
            tag.putDouble(name, value);
        }

        @Override
        public void putString(String name, String value) {
            tag.putString(name, value);
        }

        @Override
        public void putIntArray(String name, int[] value) {
            tag.putIntArray(name, value);
        }

        @Override
        public ValueOutput child(String name) {
            CompoundTag child = new CompoundTag();
            tag.put(name, child);
            return new Output(child, lookup);
        }

        @Override
        public ValueOutputList childrenList(String name) {
            ListTag list = new ListTag();
            tag.put(name, list);
            return new ValueOutputList() {
                @Override
                public ValueOutput addChild() {
                    CompoundTag child = new CompoundTag();
                    list.add(child);
                    return new Output(child, lookup);
                }

                @Override
                public void discardLast() {
                    list.removeLast();
                }

                @Override
                public boolean isEmpty() {
                    return list.isEmpty();
                }
            };
        }

        @Override
        public <T> TypedOutputList<T> list(String name, Codec<T> codec) {
            ListTag list = new ListTag();
            tag.put(name, list);
            return new TypedOutputList<>() {
                @Override
                public void add(T value) {
                    codec.encodeStart(ops(lookup), value).resultOrPartial(e -> LOGGER.warn("Could not save entry of '{}': {}", name, e)).ifPresent(list::add);
                }

                @Override
                public boolean isEmpty() {
                    return list.isEmpty();
                }
            };
        }

        @Override
        public void discard(String name) {
            tag.remove(name);
        }

        @Override
        public boolean isEmpty() {
            return tag.isEmpty();
        }
    }
}
