/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.energy;

import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * An energy buffer with a capacity and per-operation insert and extract limits. {@link #onEnergyChanged} runs after
 * a root commit that changed the amount, and after {@link #set}. Saved under the key {@code energy}.
 */
public class SimpleEnergyHandler implements EnergyHandler {
    protected final int capacity;
    protected final int maxInsert;
    protected final int maxExtract;
    protected int energy;
    private final Journal journal = new Journal();

    public SimpleEnergyHandler(int capacity) {
        this(capacity, capacity, capacity, 0);
    }

    public SimpleEnergyHandler(int capacity, int maxTransfer) {
        this(capacity, maxTransfer, maxTransfer, 0);
    }

    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract) {
        this(capacity, maxInsert, maxExtract, 0);
    }

    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract, int energy) {
        TransferPreconditions.checkNonNegative(capacity);
        TransferPreconditions.checkNonNegative(maxInsert);
        TransferPreconditions.checkNonNegative(maxExtract);
        TransferPreconditions.checkNonNegative(energy);
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
        this.energy = energy;
    }

    public void serialize(ValueOutput output) {
        output.putInt("energy", energy);
    }

    public void deserialize(ValueInput input) {
        energy = Math.max(0, input.getIntOr("energy", 0));
    }

    /** Sets the amount outside of any transaction. */
    public void set(int amount) {
        TransferPreconditions.checkNonNegative(amount);
        int before = energy;
        if (before == amount) return;
        energy = amount;
        onEnergyChanged(before);
    }

    protected void onEnergyChanged(int previousAmount) {}

    @Override
    public long getAmountAsLong() {
        return energy;
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        int moved = Math.min(Math.min(amount, maxInsert), capacity - energy);
        if (moved <= 0) return 0;
        journal.updateSnapshots(transaction);
        energy += moved;
        return moved;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        int moved = Math.min(Math.min(amount, maxExtract), energy);
        if (moved <= 0) return 0;
        journal.updateSnapshots(transaction);
        energy -= moved;
        return moved;
    }

    private final class Journal extends SnapshotJournal<Integer> {
        @Override
        protected Integer createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            energy = snapshot;
        }

        @Override
        protected void onRootCommit(Integer before) {
            if (energy != before) onEnergyChanged(before);
        }
    }
}
