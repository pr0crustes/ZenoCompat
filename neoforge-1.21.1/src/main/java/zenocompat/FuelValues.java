package zenocompat;

import java.util.LinkedHashSet;
import java.util.SequencedSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 26.1's {@code FuelValues} (the burn times a level knows, {@code level.fuelValues()}). On 1.21.1 burn times are
 * global (the furnace fuel data map plus {@code Item#getBurnTime}), so every level shares one instance. The rules turn
 * {@code level.fuelValues()} into {@link #of} and drop the values argument of {@code ItemStack.getBurnTime}.
 */
public final class FuelValues {
    private static final FuelValues INSTANCE = new FuelValues();

    private FuelValues() {}

    public static FuelValues of(Level level) {
        return INSTANCE;
    }

    public boolean isFuel(ItemStack stack) {
        return burnDuration(stack) > 0;
    }

    /** Every item that burns in a furnace, in registry order. */
    public SequencedSet<Item> fuelItems() {
        SequencedSet<Item> items = new LinkedHashSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item.getDefaultInstance().getBurnTime(null) > 0) items.add(item);
        }
        return items;
    }

    public int burnDuration(ItemStack stack) {
        return stack.isEmpty() ? 0 : stack.getBurnTime(null);
    }
}
