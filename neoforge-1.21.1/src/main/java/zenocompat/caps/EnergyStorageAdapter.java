package zenocompat.caps;

import net.neoforged.neoforge.energy.IEnergyStorage;
import zenocompat.transfer.energy.EnergyHandler;
import zenocompat.transfer.transaction.Transaction;

/** Our energy handler as NeoForge 1.21.1's {@link IEnergyStorage}, for other mods. */
public record EnergyStorageAdapter(EnergyHandler handler) implements IEnergyStorage {
    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        if (toReceive <= 0) return 0;
        try (Transaction tx = Transaction.openNestedOrRoot()) {
            int moved = handler.insert(toReceive, tx);
            if (!simulate) tx.commit();
            return moved;
        }
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        if (toExtract <= 0) return 0;
        try (Transaction tx = Transaction.openNestedOrRoot()) {
            int moved = handler.extract(toExtract, tx);
            if (!simulate) tx.commit();
            return moved;
        }
    }

    @Override
    public int getEnergyStored() {
        return handler.getAmountAsInt();
    }

    @Override
    public int getMaxEnergyStored() {
        return handler.getCapacityAsInt();
    }

    @Override
    public boolean canExtract() {
        return extractEnergy(1, true) > 0;
    }

    @Override
    public boolean canReceive() {
        return receiveEnergy(1, true) > 0;
    }
}
