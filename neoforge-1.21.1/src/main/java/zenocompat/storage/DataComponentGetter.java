package zenocompat.storage;

import net.minecraft.core.component.DataComponentType;
import org.jetbrains.annotations.Nullable;

/** Read access to data components, shaped like 26.1's {@code DataComponentGetter}. */
@FunctionalInterface
public interface DataComponentGetter {
    <T> @Nullable T get(DataComponentType<? extends T> type);
}
