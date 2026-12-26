package zenocompat.storage;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;

/**
 * 26.1's {@code BaseContainerBlockEntity.isLocked()}. 1.21.1 locks are a name key ({@link LockCode}), 26.1's are an item
 * predicate: only "has a lock" carries over.
 */
public final class Locks {
    private Locks() {}

    public static boolean isLocked(BaseContainerBlockEntity container) {
        return container.collectComponents().has(DataComponents.LOCK);
    }
}
