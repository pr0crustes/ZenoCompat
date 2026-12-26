package zenocompat;

import java.util.Iterator;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Container calls 1.21.1 lacks. */
public final class ZContainers {
    private ZContainers() {}

    /** Every slot of a container, in order (26.1 containers are {@code Iterable<ItemStack>}). */
    public static Iterable<ItemStack> stacks(Container container) {
        return () -> new Iterator<>() {
            private int slot;

            @Override
            public boolean hasNext() {
                return slot < container.getContainerSize();
            }

            @Override
            public ItemStack next() {
                return container.getItem(slot++);
            }
        };
    }
}
