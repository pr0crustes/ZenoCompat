package zenocompat.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;

/**
 * 26.1's {@code ContainerHelper.saveAllItems / loadAllItems} with value IO, over 1.21.1's tag versions (the rules send
 * every call here; the tag overloads pass 1.21.1 calls on).
 */
public final class Containers {
    private Containers() {}

    public static void saveAllItems(ValueOutput output, NonNullList<ItemStack> items) {
        ContainerHelper.saveAllItems(TagValueIO.tagOf(output), items, TagValueIO.lookupOf(output));
    }

    public static void saveAllItems(ValueOutput output, NonNullList<ItemStack> items, boolean alwaysPutTag) {
        ContainerHelper.saveAllItems(TagValueIO.tagOf(output), items, alwaysPutTag, TagValueIO.lookupOf(output));
    }

    public static void loadAllItems(ValueInput input, NonNullList<ItemStack> items) {
        ContainerHelper.loadAllItems(TagValueIO.tagOf(input), items, input.lookup());
    }

    public static CompoundTag saveAllItems(CompoundTag tag, NonNullList<ItemStack> items, HolderLookup.Provider registries) {
        return ContainerHelper.saveAllItems(tag, items, registries);
    }

    public static CompoundTag saveAllItems(CompoundTag tag, NonNullList<ItemStack> items, boolean alwaysPutTag, HolderLookup.Provider registries) {
        return ContainerHelper.saveAllItems(tag, items, alwaysPutTag, registries);
    }

    public static void loadAllItems(CompoundTag tag, NonNullList<ItemStack> items, HolderLookup.Provider registries) {
        ContainerHelper.loadAllItems(tag, items, registries);
    }
}
