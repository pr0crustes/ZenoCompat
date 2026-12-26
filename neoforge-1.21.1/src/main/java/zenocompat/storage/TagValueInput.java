package zenocompat.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** 26.1's {@code TagValueInput} entry point over {@link TagValueIO}. */
public final class TagValueInput {
    private TagValueInput() {}

    public static ValueInput create(ProblemReporter reporter, HolderLookup.Provider registries, CompoundTag tag) {
        return TagValueIO.input(tag, registries);
    }
}
