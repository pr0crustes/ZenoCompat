package zenocompat.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.Transaction;

/** Our item handler as NeoForge 1.21.1's {@link IItemHandler}, for other mods. */
public record ItemHandlerAdapter(ResourceHandler<ItemResource> handler) implements IItemHandler {
    @Override
    public int getSlots() {
        return handler.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return handler.getResource(slot).toStack(handler.getAmountAsInt(slot));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        int moved;
        try (Transaction tx = Transaction.openNestedOrRoot()) {
            moved = handler.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
            if (!simulate) tx.commit();
        }
        return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemResource resource = handler.getResource(slot);
        if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        int moved;
        try (Transaction tx = Transaction.openNestedOrRoot()) {
            moved = handler.extract(slot, resource, amount, tx);
            if (!simulate) tx.commit();
        }
        return resource.toStack(moved);
    }

    @Override
    public int getSlotLimit(int slot) {
        return handler.getCapacityAsInt(slot, ItemResource.EMPTY);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return handler.isValid(slot, ItemResource.of(stack));
    }
}
