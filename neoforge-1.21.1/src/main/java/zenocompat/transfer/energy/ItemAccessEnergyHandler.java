/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.energy;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Energy stored in an integer data component of the item in an {@link ItemAccess}. Every item of the access holds
 * the same amount, so amounts and capacities are per item times the access amount, and a change exchanges all of
 * them at once.
 */
public class ItemAccessEnergyHandler implements EnergyHandler {
    protected final ItemAccess itemAccess;
    /** The item the handler was made for: another item in the access (it was swapped out) holds nothing. */
    protected final Item validItem;
    protected final DataComponentType<Integer> energyComponent;
    protected final int capacity;
    protected final int maxInsert;
    protected final int maxExtract;

    public ItemAccessEnergyHandler(ItemAccess itemAccess, DataComponentType<Integer> energyComponent, int capacity) {
        this(itemAccess, energyComponent, capacity, capacity, capacity);
    }

    public ItemAccessEnergyHandler(ItemAccess itemAccess, DataComponentType<Integer> energyComponent, int capacity, int maxTransfer) {
        this(itemAccess, energyComponent, capacity, maxTransfer, maxTransfer);
    }

    public ItemAccessEnergyHandler(ItemAccess itemAccess, DataComponentType<Integer> energyComponent, int capacity, int maxInsert, int maxExtract) {
        TransferPreconditions.checkNonNegative(capacity);
        TransferPreconditions.checkNonNegative(maxInsert);
        TransferPreconditions.checkNonNegative(maxExtract);
        this.itemAccess = itemAccess;
        this.validItem = itemAccess.getResource().getItem();
        this.energyComponent = energyComponent;
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
    }

    /** Energy of one item. */
    protected int getAmountFrom(ItemResource accessResource) {
        if (!accessResource.is(validItem)) return 0;
        Integer stored = accessResource.get(energyComponent);
        return stored == null ? 0 : Math.max(0, Math.min(stored, capacity));
    }

    /** The item holding {@code newAmount} per item; an empty resource refuses the change. */
    protected @Nullable ItemResource update(ItemResource accessResource, int newAmount) {
        return accessResource.with(energyComponent, newAmount);
    }

    @Override
    public long getAmountAsLong() {
        return (long) itemAccess.getAmount() * getAmountFrom(itemAccess.getResource());
    }

    @Override
    public long getCapacityAsLong() {
        return itemAccess.getResource().is(validItem) ? (long) itemAccess.getAmount() * capacity : 0;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        return change(Math.min(amount, maxInsert), true, transaction);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        return change(Math.min(amount, maxExtract), false, transaction);
    }

    private int change(int amount, boolean insert, TransactionContext transaction) {
        int count = itemAccess.getAmount();
        ItemResource resource = itemAccess.getResource();
        if (count <= 0 || !resource.is(validItem)) return 0;
        int have = getAmountFrom(resource);
        int perItem = Math.min(amount / count, insert ? capacity - have : have);
        if (perItem <= 0) return 0;
        ItemResource changed = update(resource, insert ? have + perItem : have - perItem);
        if (changed == null || changed.isEmpty()) return 0;
        return perItem * itemAccess.exchange(changed, count, transaction);
    }
}
