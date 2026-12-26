package zenocompat.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** 26.1's {@code TagValueOutput} entry points over {@link TagValueIO}. */
public final class TagValueOutput implements ValueOutput {
    /** A writer whose result is read with {@link #buildResult()}. */
    public static TagValueOutput createWithContext(ProblemReporter reporter, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        return new TagValueOutput(tag, TagValueIO.output(tag, registries), registries);
    }

        private final CompoundTag tag;
        private final ValueOutput output;
        private final HolderLookup.Provider lookup;

        private TagValueOutput(CompoundTag tag, ValueOutput output, HolderLookup.Provider lookup) {
            this.tag = tag;
            this.output = output;
            this.lookup = lookup;
        }

        HolderLookup.Provider lookup() {
            return lookup;
        }

        public CompoundTag buildResult() {
            return tag;
        }

        @Override
        public <T> void store(String name, com.mojang.serialization.Codec<T> codec, T value) {
            output.store(name, codec, value);
        }

        @Override
        public <T> void storeNullable(String name, com.mojang.serialization.Codec<T> codec, @org.jetbrains.annotations.Nullable T value) {
            output.storeNullable(name, codec, value);
        }

        @Override
        public void putBoolean(String name, boolean value) {
            output.putBoolean(name, value);
        }

        @Override
        public void putByte(String name, byte value) {
            output.putByte(name, value);
        }

        @Override
        public void putShort(String name, short value) {
            output.putShort(name, value);
        }

        @Override
        public void putInt(String name, int value) {
            output.putInt(name, value);
        }

        @Override
        public void putLong(String name, long value) {
            output.putLong(name, value);
        }

        @Override
        public void putFloat(String name, float value) {
            output.putFloat(name, value);
        }

        @Override
        public void putDouble(String name, double value) {
            output.putDouble(name, value);
        }

        @Override
        public void putString(String name, String value) {
            output.putString(name, value);
        }

        @Override
        public void putIntArray(String name, int[] value) {
            output.putIntArray(name, value);
        }

        @Override
        public ValueOutput child(String name) {
            return output.child(name);
        }

        @Override
        public ValueOutputList childrenList(String name) {
            return output.childrenList(name);
        }

        @Override
        public <T> TypedOutputList<T> list(String name, com.mojang.serialization.Codec<T> codec) {
            return output.list(name, codec);
        }

        @Override
        public void discard(String name) {
            output.discard(name);
        }

        @Override
        public boolean isEmpty() {
            return output.isEmpty();
        }
    }
