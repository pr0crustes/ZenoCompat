/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.item.VanillaContainerWrapper
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18 to 2026-12-20.
 */
package zenocompat.transfer.item;

import com.google.common.collect.MapMaker;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * A vanilla {@link Container} as a transactional item handler. Changes are made on the container at once (each slot
 * keeps a copy of its stack to roll back to) and {@link Container#setChanged()} runs after the root commit.
 */
public final class VanillaContainerWrapper implements ResourceHandler<ItemResource> {
    /**
     * Weak keys (identity) and weak values: a wrapper references its container, so with weak keys only the entry would
     * never be cleared. The entry lives while a wrapper is in use.
     */
    private static final Map<Container, VanillaContainerWrapper> CACHE = new MapMaker().weakKeys().weakValues().makeMap();

    private final Container container;
    private final List<SlotJournal> journals = new ArrayList<>();
    private final ChangeJournal changed = new ChangeJournal();

    private VanillaContainerWrapper(Container container) {
        this.container = container;
    }

    /** The wrapper of {@code container}, shared while the container lives (so nested transactions see one state). */
    public static ResourceHandler<ItemResource> of(Container container) {
        return CACHE.computeIfAbsent(container, VanillaContainerWrapper::new);
    }

    /** A new wrapper (not shared). */
    public static ResourceHandler<ItemResource> ofUncached(Container container) {
        return new VanillaContainerWrapper(container);
    }

    public Container getContainer() {
        return container;
    }

    private SlotJournal journal(int index) {
        while (journals.size() <= index) journals.add(new SlotJournal(journals.size()));
        return journals.get(index);
    }

    @Override
    public int size() {
        return container.getContainerSize();
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(container.getItem(Objects.checkIndex(index, size())));
    }

    @Override
    public long getAmountAsLong(int index) {
        return container.getItem(Objects.checkIndex(index, size())).getCount();
    }

    /** Vanilla checks the current stack in these containers' canPlaceItem, so the limits are special-cased as in 26.1. */
    private int limit(int index, ItemResource resource) {
        if (index == 1 && resource.is(Items.BUCKET) && container instanceof AbstractFurnaceBlockEntity) return 1;
        if (index < 3 && container instanceof BrewingStandBlockEntity) return 1;
        return container.getMaxStackSize(resource.toStack());
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        Objects.checkIndex(index, size());
        if (resource.isEmpty()) return container.getMaxStackSize();
        return isValid(index, resource) ? limit(index, resource) : 0;
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return container.canPlaceItem(Objects.checkIndex(index, size()), resource.toStack());
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        ItemStack current = container.getItem(Objects.checkIndex(index, size()));
        if (!current.isEmpty() && !resource.matches(current)) return 0;
        if (!isValid(index, resource)) return 0;
        int moved = Math.min(amount, limit(index, resource) - current.getCount());
        if (moved <= 0) return 0;
        set(index, resource.toStack(current.getCount() + moved), transaction);
        return moved;
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        ItemStack current = container.getItem(Objects.checkIndex(index, size()));
        if (current.isEmpty() || !resource.matches(current)) return 0;
        int moved = Math.min(amount, current.getCount());
        if (moved <= 0) return 0;
        set(index, resource.toStack(current.getCount() - moved), transaction);
        return moved;
    }

    private void set(int index, ItemStack stack, TransactionContext transaction) {
        journal(index).updateSnapshots(transaction);
        changed.updateSnapshots(transaction);
        container.setItem(index, stack);
    }

    private final class SlotJournal extends SnapshotJournal<ItemStack> {
        private final int index;

        SlotJournal(int index) {
            this.index = index;
        }

        @Override
        protected ItemStack createSnapshot() {
            return container.getItem(index).copy();
        }

        @Override
        protected void revertToSnapshot(ItemStack snapshot) {
            container.setItem(index, snapshot);
        }
    }

    /** Runs setChanged once per root commit that changed a slot. */
    private final class ChangeJournal extends SnapshotJournal<Boolean> {
        @Override
        protected Boolean createSnapshot() {
            return Boolean.TRUE;
        }

        @Override
        protected void revertToSnapshot(Boolean snapshot) {}

        @Override
        protected void onRootCommit(Boolean originalState) {
            container.setChanged();
        }
    }
}
