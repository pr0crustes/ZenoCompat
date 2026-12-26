package zenocompat.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Another mod's item {@link IItemHandler} (an item that holds items) as a transactional handler: the change runs on a
 * copy of one item and the changed item is exchanged through the access, inside the transaction.
 */
public final class ForeignItemItems implements ResourceHandler<ItemResource> {
    private final ItemAccess access;

    public ForeignItemItems(ItemAccess access) {
        this.access = access;
    }

    private static @Nullable IItemHandler handler(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getCapability(Capabilities.ItemHandler.ITEM);
    }

    private @Nullable IItemHandler current() {
        return handler(access.getResource().toStack());
    }

    @Override
    public int size() {
        IItemHandler handler = current();
        return handler == null ? 0 : handler.getSlots();
    }

    @Override
    public ItemResource getResource(int index) {
        IItemHandler handler = current();
        return handler == null ? ItemResource.EMPTY : ItemResource.of(handler.getStackInSlot(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        IItemHandler handler = current();
        return handler == null ? 0 : (long) handler.getStackInSlot(index).getCount() * access.getAmount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        IItemHandler handler = current();
        return handler == null ? 0 : (long) handler.getSlotLimit(index) * access.getAmount();
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        IItemHandler handler = current();
        return handler != null && handler.isItemValid(index, resource.toStack());
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int count = access.getAmount();
        if (amount == 0 || count <= 0) return 0;
        ItemStack copy = access.getResource().toStack();
        IItemHandler handler = handler(copy);
        if (handler == null) return 0;
        int perItem = amount / count;
        if (perItem <= 0) return 0;
        int moved = perItem - handler.insertItem(index, resource.toStack(perItem), false).getCount();
        if (moved <= 0) return 0;
        return moved * ForeignItemFluids.exchange(access, copy, count, transaction);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int count = access.getAmount();
        if (amount == 0 || count <= 0) return 0;
        ItemStack copy = access.getResource().toStack();
        IItemHandler handler = handler(copy);
        if (handler == null || !resource.matches(handler.getStackInSlot(index))) return 0;
        int moved = handler.extractItem(index, amount / count, false).getCount();
        if (moved <= 0) return 0;
        return moved * ForeignItemFluids.exchange(access, copy, count, transaction);
    }
}
