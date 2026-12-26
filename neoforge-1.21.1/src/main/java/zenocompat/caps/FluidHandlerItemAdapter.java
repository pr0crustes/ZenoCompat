package zenocompat.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.access.StackItemAccess;
import zenocompat.transfer.fluid.FluidResource;

/**
 * Our item fluid handler as NeoForge 1.21.1's {@link IFluidHandlerItem}, for other mods. The handler works through a
 * replaceable stack access: the container is the original stack, changed in place, or the item that replaced it.
 */
public final class FluidHandlerItemAdapter implements IFluidHandlerItem {
    private final StackItemAccess access;
    private final FluidHandlerAdapter fluids;

    public FluidHandlerItemAdapter(StackItemAccess access, ResourceHandler<FluidResource> handler) {
        this.access = access;
        this.fluids = new FluidHandlerAdapter(handler);
    }

    @Override
    public ItemStack getContainer() {
        return access.result();
    }

    @Override
    public int getTanks() {
        return fluids.getTanks();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return fluids.getFluidInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return fluids.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return fluids.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return fluids.fill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return fluids.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return fluids.drain(maxDrain, action);
    }
}
