package zenocompat.caps;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.fluid.FluidResource;
import zenocompat.transfer.transaction.Transaction;

/** Our fluid handler as NeoForge 1.21.1's {@link IFluidHandler}, for other mods. */
public record FluidHandlerAdapter(ResourceHandler<FluidResource> handler) implements IFluidHandler {
    @Override
    public int getTanks() {
        return handler.size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return handler.getResource(tank).toStack(handler.getAmountAsInt(tank));
    }

    @Override
    public int getTankCapacity(int tank) {
        return handler.getCapacityAsInt(tank, handler.getResource(tank));
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return handler.isValid(tank, FluidResource.of(stack));
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return 0;
        try (Transaction tx = Transaction.openNestedOrRoot()) {
            int moved = handler.insert(FluidResource.of(resource), resource.getAmount(), tx);
            if (action.execute()) tx.commit();
            return moved;
        }
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return FluidStack.EMPTY;
        FluidResource fluid = FluidResource.of(resource);
        try (Transaction tx = Transaction.openNestedOrRoot()) {
            int moved = handler.extract(fluid, resource.getAmount(), tx);
            if (action.execute()) tx.commit();
            return fluid.toStack(moved);
        }
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (int tank = 0; tank < handler.size(); tank++) {
            FluidResource fluid = handler.getResource(tank);
            if (fluid.isEmpty() || handler.getAmountAsLong(tank) == 0) continue;
            return drain(fluid.toStack(maxDrain), action);
        }
        return FluidStack.EMPTY;
    }
}
