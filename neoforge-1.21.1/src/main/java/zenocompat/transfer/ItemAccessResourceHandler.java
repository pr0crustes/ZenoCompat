/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.ItemAccessResourceHandler
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer;

import java.util.Objects;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.resource.Resource;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * A handler whose contents live in the item of an {@link ItemAccess} (usually in a data component). Subclasses read
 * the contents of one item and build the item with new contents; every item of the access holds the same contents,
 * so amounts are per item times the access amount and a change exchanges all of them.
 */
public abstract class ItemAccessResourceHandler<T extends Resource> implements ResourceHandler<T> {
    protected final ItemAccess itemAccess;
    protected final int size;

    protected ItemAccessResourceHandler(ItemAccess itemAccess, int size) {
        this.itemAccess = itemAccess;
        this.size = size;
    }

    /** The resource at {@code index} in one item. */
    protected abstract T getResourceFrom(ItemResource accessResource, int index);

    /** The amount at {@code index} in one item. */
    protected abstract int getAmountFrom(ItemResource accessResource, int index);

    /**
     * The item with {@code newAmount} of {@code newResource} at {@code index}: null when the item is used up, an
     * empty resource when the change is refused.
     */
    protected abstract @Nullable ItemResource update(ItemResource accessResource, int index, T newResource, int newAmount);

    @Override
    public boolean isValid(int index, T resource) {
        return true;
    }

    /** Capacity of one item at {@code index} for {@code resource} (an estimate when it is empty). */
    protected abstract int getCapacity(int index, T resource);

    @Override
    public int size() {
        return size;
    }

    @Override
    public T getResource(int index) {
        Objects.checkIndex(index, size);
        return getResourceFrom(itemAccess.getResource(), index);
    }

    @Override
    public long getAmountAsLong(int index) {
        Objects.checkIndex(index, size);
        return (long) itemAccess.getAmount() * getAmountFrom(itemAccess.getResource(), index);
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        Objects.checkIndex(index, size);
        return resource.isEmpty() || isValid(index, resource) ? (long) itemAccess.getAmount() * getCapacity(index, resource) : 0;
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        Objects.checkIndex(index, size);
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int count = itemAccess.getAmount();
        if (count <= 0) return 0;
        ItemResource item = itemAccess.getResource();
        int have = getAmountFrom(item, index);
        if (have != 0 && !resource.equals(getResourceFrom(item, index))) return 0;
        if (!isValid(index, resource)) return 0;
        int perItem = Math.min(amount / count, getCapacity(index, resource) - have);
        if (perItem <= 0) return 0;
        return perItem * apply(item, update(item, index, resource, have + perItem), count, transaction);
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        Objects.checkIndex(index, size);
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int count = itemAccess.getAmount();
        if (count <= 0) return 0;
        ItemResource item = itemAccess.getResource();
        if (!resource.equals(getResourceFrom(item, index))) return 0;
        int have = getAmountFrom(item, index);
        int perItem = Math.min(amount / count, have);
        if (perItem <= 0) return 0;
        return perItem * apply(item, update(item, index, resource, have - perItem), count, transaction);
    }

    /** Swaps every item of the access for {@code changed}; returns how many items were swapped. */
    private int apply(ItemResource item, @Nullable ItemResource changed, int count, TransactionContext transaction) {
        if (changed == null) return itemAccess.extract(item, count, transaction);
        if (changed.isEmpty()) return 0;
        return itemAccess.exchange(changed, count, transaction);
    }
}
