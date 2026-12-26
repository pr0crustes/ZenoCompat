package zenocompat.caps;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.fluid.FluidResource;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Another mod's {@link IFluidHandler} as a transactional handler. NeoForge 1.21.1 fills and drains the handler as a
 * whole, not per tank, so only index 0 (and the index-less calls) move fluid.
 */
public final class ForeignFluids implements ResourceHandler<FluidResource> {
    private static final int WHOLE = -1;
    private final IFluidHandler handler;
    private final DeferredOps ops;

    public ForeignFluids(IFluidHandler handler) {
        this.handler = handler;
        this.ops = new DeferredOps(handler);
    }

    @Override
    public int size() {
        return handler.getTanks();
    }

    @Override
    public FluidResource getResource(int index) {
        return FluidResource.of(handler.getFluidInTank(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return handler.getFluidInTank(index).getAmount();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return handler.getTankCapacity(index);
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return handler.isFluidValid(index, resource.toStack(1));
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return index == 0 ? insert(resource, amount, transaction) : 0;
    }

    @Override
    public int insert(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) return 0;
        DeferredOps ledger = ops.active();
        int planned = ledger.planned(WHOLE, true, resource);
        if (planned < 0) return 0;
        int moved = Math.min(amount, handler.fill(resource.toStack(planned + amount), FluidAction.SIMULATE) - planned);
        if (moved > 0) {
            ledger.plan(new DeferredOps.Op(WHOLE, moved, () -> handler.fill(resource.toStack(moved), FluidAction.EXECUTE), "fill " + resource, true, resource), transaction);
        }
        return Math.max(0, moved);
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return index == 0 ? extract(resource, amount, transaction) : 0;
    }

    @Override
    public int extract(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) return 0;
        DeferredOps ledger = ops.active();
        int planned = ledger.planned(WHOLE, false, resource);
        if (planned < 0) return 0;
        FluidStack out = handler.drain(resource.toStack(planned + amount), FluidAction.SIMULATE);
        if (!resource.matches(out)) return 0;
        int moved = Math.min(amount, out.getAmount() - planned);
        if (moved > 0) {
            ledger.plan(new DeferredOps.Op(WHOLE, moved, () -> handler.drain(resource.toStack(moved), FluidAction.EXECUTE).getAmount(), "drain " + resource, false, resource), transaction);
        }
        return Math.max(0, moved);
    }
}
