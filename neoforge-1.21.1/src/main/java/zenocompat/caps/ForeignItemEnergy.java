package zenocompat.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.energy.EnergyHandler;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Another mod's item {@link IEnergyStorage} as a transactional handler: the change runs on a copy of one item and
 * the changed item is exchanged through the access (every item of the access the same), inside the transaction.
 */
public final class ForeignItemEnergy implements EnergyHandler {
    private final ItemAccess access;

    public ForeignItemEnergy(ItemAccess access) {
        this.access = access;
    }

    private static @Nullable IEnergyStorage storage(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getCapability(Capabilities.EnergyStorage.ITEM);
    }

    @Override
    public long getAmountAsLong() {
        IEnergyStorage storage = storage(access.getResource().toStack());
        return storage == null ? 0 : (long) storage.getEnergyStored() * access.getAmount();
    }

    @Override
    public long getCapacityAsLong() {
        IEnergyStorage storage = storage(access.getResource().toStack());
        return storage == null ? 0 : (long) storage.getMaxEnergyStored() * access.getAmount();
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        return change(amount, true, transaction);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        return change(amount, false, transaction);
    }

    private int change(int amount, boolean insert, TransactionContext transaction) {
        int count = access.getAmount();
        if (amount <= 0 || count <= 0) return 0;
        ItemStack copy = access.getResource().toStack();
        IEnergyStorage storage = storage(copy);
        if (storage == null) return 0;
        int perItem = insert ? storage.receiveEnergy(amount / count, false) : storage.extractEnergy(amount / count, false);
        if (perItem <= 0) return 0;
        return perItem * ForeignItemFluids.exchange(access, copy, count, transaction);
    }
}
