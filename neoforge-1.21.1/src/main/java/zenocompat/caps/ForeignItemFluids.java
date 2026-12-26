package zenocompat.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.fluid.FluidResource;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Another mod's {@link IFluidHandlerItem} (buckets included) as a transactional handler: the fill or drain runs on a
 * copy of one item and the resulting container is exchanged through the access, inside the transaction. NeoForge
 * 1.21.1 fills and drains a container as a whole, so only index 0 (and the index-less calls) move fluid.
 */
public final class ForeignItemFluids implements ResourceHandler<FluidResource> {
    private final ItemAccess access;

    public ForeignItemFluids(ItemAccess access) {
        this.access = access;
    }

    private static @Nullable IFluidHandlerItem handler(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getCapability(Capabilities.FluidHandler.ITEM);
    }

    /** Swaps every item of the access for {@code changed} (none left when it is empty); returns the items swapped. */
    static int exchange(ItemAccess access, ItemStack changed, int count, TransactionContext transaction) {
        ItemResource before = access.getResource();
        if (changed.isEmpty()) return access.extract(before, count, transaction);
        if (changed.getCount() != 1) return 0;
        return access.exchange(ItemResource.of(changed), count, transaction);
    }

    private @Nullable IFluidHandlerItem current() {
        return handler(access.getResource().toStack());
    }

    @Override
    public int size() {
        IFluidHandlerItem handler = current();
        return handler == null ? 0 : handler.getTanks();
    }

    @Override
    public FluidResource getResource(int index) {
        IFluidHandlerItem handler = current();
        return handler == null ? FluidResource.EMPTY : FluidResource.of(handler.getFluidInTank(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        IFluidHandlerItem handler = current();
        return handler == null ? 0 : (long) handler.getFluidInTank(index).getAmount() * access.getAmount();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        IFluidHandlerItem handler = current();
        return handler == null ? 0 : (long) handler.getTankCapacity(index) * access.getAmount();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        IFluidHandlerItem handler = current();
        return handler != null && handler.isFluidValid(index, resource.toStack(1));
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return index == 0 ? insert(resource, amount, transaction) : 0;
    }

    @Override
    public int insert(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int count = access.getAmount();
        if (amount == 0 || count <= 0) return 0;
        ItemStack copy = access.getResource().toStack();
        IFluidHandlerItem handler = handler(copy);
        if (handler == null) return 0;
        int perItem = handler.fill(resource.toStack(amount / count), FluidAction.EXECUTE);
        if (perItem <= 0) return 0;
        return perItem * exchange(access, handler.getContainer(), count, transaction);
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return index == 0 ? extract(resource, amount, transaction) : 0;
    }

    @Override
    public int extract(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int count = access.getAmount();
        if (amount == 0 || count <= 0) return 0;
        ItemStack copy = access.getResource().toStack();
        IFluidHandlerItem handler = handler(copy);
        if (handler == null) return 0;
        FluidStack drained = handler.drain(resource.toStack(amount / count), FluidAction.EXECUTE);
        if (drained.isEmpty() || !resource.matches(drained)) return 0;
        return drained.getAmount() * exchange(access, handler.getContainer(), count, transaction);
    }
}
