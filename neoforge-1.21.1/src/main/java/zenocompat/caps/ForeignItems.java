package zenocompat.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.TransactionContext;

/** Another mod's {@link IItemHandler} as a transactional handler (changes applied on root commit). */
public final class ForeignItems implements ResourceHandler<ItemResource> {
    private final IItemHandler handler;
    private final DeferredOps ops;

    public ForeignItems(IItemHandler handler) {
        this.handler = handler;
        this.ops = new DeferredOps(handler);
    }

    @Override
    public int size() {
        return handler.getSlots();
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(handler.getStackInSlot(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return handler.getStackInSlot(index).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        int limit = handler.getSlotLimit(index);
        return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return handler.isItemValid(index, resource.toStack());
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) return 0;
        DeferredOps ledger = ops.active();
        int planned = ledger.planned(index, true, resource);
        if (planned < 0) return 0;
        // Simulate what is planned here plus this insert: the slot as it will be when the plan is applied.
        ItemStack left = handler.insertItem(index, resource.toStack(planned + amount), true);
        int moved = Math.min(amount, planned + amount - left.getCount() - planned);
        if (moved > 0) {
            ledger.plan(new DeferredOps.Op(index, moved, () -> moved - handler.insertItem(index, resource.toStack(moved), false).getCount(),
                    "insert " + resource, true, resource), transaction);
        }
        return Math.max(0, moved);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0 || !resource.matches(handler.getStackInSlot(index))) return 0;
        DeferredOps ledger = ops.active();
        int planned = ledger.planned(index, false, resource);
        if (planned < 0) return 0;
        ItemStack out = handler.extractItem(index, planned + amount, true);
        if (!resource.matches(out)) return 0;
        int moved = Math.min(amount, out.getCount() - planned);
        if (moved > 0) {
            ledger.plan(new DeferredOps.Op(index, moved, () -> handler.extractItem(index, moved, false).getCount(), "extract " + resource, false, resource), transaction);
        }
        return Math.max(0, moved);
    }
}
