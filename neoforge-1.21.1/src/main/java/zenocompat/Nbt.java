package zenocompat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import zenocompat.storage.ValueInput;

/**
 * 26.1's {@code CompoundTag} getters with defaults, for 1.21.1 tags. The rules turn every {@code x.getIntOr(..)} (and
 * the other getters) into a call here; the {@link ValueInput} overloads pass those on, so the receiver's type decides.
 */
public final class Nbt {
    private Nbt() {}

    public static int getIntOr(CompoundTag tag, String key, int fallback) {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getInt(key) : fallback;
    }

    public static long getLongOr(CompoundTag tag, String key, long fallback) {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getLong(key) : fallback;
    }

    public static float getFloatOr(CompoundTag tag, String key, float fallback) {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(key) : fallback;
    }

    public static double getDoubleOr(CompoundTag tag, String key, double fallback) {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getDouble(key) : fallback;
    }

    public static boolean getBooleanOr(CompoundTag tag, String key, boolean fallback) {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getBoolean(key) : fallback;
    }

    public static String getStringOr(CompoundTag tag, String key, String fallback) {
        return tag.contains(key, Tag.TAG_STRING) ? tag.getString(key) : fallback;
    }

    public static CompoundTag getCompoundOrEmpty(CompoundTag tag, String key) {
        return tag.getCompound(key);
    }

    /** 26.1's {@code ListTag.getCompoundOrEmpty(int)}. */
    public static CompoundTag getCompoundOrEmpty(ListTag list, int index) {
        return list.getCompound(index);
    }

    public static ListTag getListOrEmpty(CompoundTag tag, String key) {
        Tag value = tag.get(key);
        return value instanceof ListTag list ? list : new ListTag();
    }

    // ---- the same calls on a ValueInput (26.1 names them alike)

    public static int getIntOr(ValueInput input, String key, int fallback) {
        return input.getIntOr(key, fallback);
    }

    public static long getLongOr(ValueInput input, String key, long fallback) {
        return input.getLongOr(key, fallback);
    }

    public static float getFloatOr(ValueInput input, String key, float fallback) {
        return input.getFloatOr(key, fallback);
    }

    public static double getDoubleOr(ValueInput input, String key, double fallback) {
        return input.getDoubleOr(key, fallback);
    }

    public static boolean getBooleanOr(ValueInput input, String key, boolean fallback) {
        return input.getBooleanOr(key, fallback);
    }

    public static String getStringOr(ValueInput input, String key, String fallback) {
        return input.getStringOr(key, fallback);
    }
}
