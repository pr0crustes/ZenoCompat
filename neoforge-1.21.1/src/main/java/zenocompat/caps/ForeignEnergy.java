package zenocompat.caps;

import net.neoforged.neoforge.energy.IEnergyStorage;
import zenocompat.transfer.energy.EnergyHandler;
import zenocompat.transfer.transaction.TransactionContext;

/** Another mod's {@link IEnergyStorage} as a transactional handler (changes applied on root commit). */
public final class ForeignEnergy implements EnergyHandler {
    private static final int INSERT = 0;
    private static final int EXTRACT = 1;
    private static final Object ENERGY = new Object();
    private final IEnergyStorage storage;
    private final DeferredOps ops;

    public ForeignEnergy(IEnergyStorage storage) {
        this.storage = storage;
        this.ops = new DeferredOps(storage);
    }

    /** The wrapped storage, for code that needs to tell other mods' storages apart. */
    public IEnergyStorage storage() {
        return storage;
    }

    @Override
    public long getAmountAsLong() {
        return storage.getEnergyStored();
    }

    @Override
    public long getCapacityAsLong() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        if (amount <= 0 || !storage.canReceive()) return 0;
        DeferredOps ledger = ops.active();
        int planned = ledger.planned(INSERT, true, ENERGY);
        if (planned < 0) return 0;
        int moved = (int) Math.min(amount, (long) storage.receiveEnergy(saturate(planned, amount), true) - planned);
        if (moved > 0) ledger.plan(new DeferredOps.Op(INSERT, moved, () -> storage.receiveEnergy(moved, false), "receive energy", true, ENERGY), transaction);
        return Math.max(0, moved);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        if (amount <= 0 || !storage.canExtract()) return 0;
        DeferredOps ledger = ops.active();
        int planned = ledger.planned(EXTRACT, false, ENERGY);
        if (planned < 0) return 0;
        int moved = (int) Math.min(amount, (long) storage.extractEnergy(saturate(planned, amount), true) - planned);
        if (moved > 0) ledger.plan(new DeferredOps.Op(EXTRACT, moved, () -> storage.extractEnergy(moved, false), "extract energy", false, ENERGY), transaction);
        return Math.max(0, moved);
    }

    private static int saturate(int planned, int amount) {
        return (int) Math.min(Integer.MAX_VALUE, (long) planned + amount);
    }
}
