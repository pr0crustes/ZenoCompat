package zenocompat;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/** Base of menus: 26.1's {@code addStandardInventorySlots} on 1.21.1. */
public abstract class ZContainerMenu extends AbstractContainerMenu {
    protected ZContainerMenu(@Nullable MenuType<?> type, int containerId) {
        super(type, containerId);
    }

    /** The player's 27 inventory slots, then 18 px below them the 9 hotbar slots. */
    protected void addStandardInventorySlots(Inventory inventory, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column + row * 9 + 9, left + column * 18, top + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, left + column * 18, top + 58));
    }
}
